package com.alarm.detection.cgv

import com.alarm.detection.Showtime
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * CGV 응답을 해석하고 형식을 검사한다.
 *
 * 기대한 형식이 아니면(JSON 아님, statusCode != 0, 필수 필드 없음) [CgvResponseException]을 던진다.
 * 그 사이클의 결과는 버려지고 이전 상태가 유지된다.
 */
class CgvApi(
    private val source: CgvRawSource,
    private val mapper: JsonMapper = JsonMapper.shared(),
) {

    /** 영화의 용산 IMAX 상영 날짜. */
    fun imaxDates(movieNo: String): Set<LocalDate> =
        fetchData(CgvRequest.ImaxDates(movieNo))
            .map { parseDate(it.requiredString("scnYmd")) }
            .toSet()

    /** 날짜의 용산 IMAX 회차 수(모든 영화 합계). 목록에 아이맥스 항목이 없으면 0. */
    fun imaxShowtimeCount(date: LocalDate): Int {
        val imax = fetchData(CgvRequest.SpecialHallCounts(date)).firstOrNull {
            it.optionalString("comCd") == HALL_GRADE_CODE && it.optionalString("comCdval") == IMAX_GRADE
        } ?: return 0
        val raw = imax.requiredString("schdCnt")
        return raw.toIntOrNull() ?: throw CgvResponseException("schdCnt가 숫자가 아님: '$raw'")
    }

    /** 영화 + 날짜의 용산 IMAX 회차. 다른 포맷과 다른 극장 회차는 거른다. */
    fun imaxShowtimes(movieNo: String, date: LocalDate): List<Showtime> =
        fetchData(CgvRequest.Schedule(movieNo, date))
            .filter { it.requiredString("siteNo") == CgvRequest.SITE_NO }
            .filter { it.requiredString("tcscnsGradCd") == IMAX_GRADE }
            .map {
                Showtime(
                    movieNo = it.requiredString("movNo"),
                    movieName = it.requiredString("movNm"),
                    date = parseDate(it.requiredString("scnYmd")),
                    hallNo = it.requiredString("scnsNo"),
                    hallName = it.requiredString("scnsNm"),
                    startTime = it.requiredString("scnsrtTm"),
                    endTime = it.requiredString("scnendTm"),
                    format = it.optionalString("movkndDsplNm") ?: "",
                )
            }

    private fun fetchData(request: CgvRequest): List<JsonNode> {
        val body = source.fetch(request)
        val root = try {
            mapper.readTree(body)
        } catch (e: JacksonException) {
            throw CgvResponseException("JSON이 아닌 응답 (${request.path}): ${body.take(80)}", e)
        }
        if (root == null || !root.isObject) {
            throw CgvResponseException("응답 최상위가 객체가 아님 (${request.path})")
        }
        val status = root.get("statusCode")
        if (status == null || !status.isNumber || status.asInt() != 0) {
            throw CgvResponseException("statusCode가 0이 아님 (${request.path}): $status, ${root.get("statusMessage")}")
        }
        val data = root.get("data")
        if (data == null || !data.isArray) {
            throw CgvResponseException("data가 배열이 아님 (${request.path})")
        }
        return data.toList()
    }

    private fun parseDate(raw: String): LocalDate = try {
        LocalDate.parse(raw, CgvRequest.CGV_DATE)
    } catch (e: DateTimeParseException) {
        throw CgvResponseException("날짜 형식이 아님: '$raw'", e)
    }

    private fun JsonNode.requiredString(field: String): String {
        val value = get(field)
        if (value == null || !value.isString || value.stringValue().isBlank()) {
            throw CgvResponseException("필수 필드 '$field'가 없거나 비어 있음")
        }
        return value.stringValue()
    }

    private fun JsonNode.optionalString(field: String): String? =
        get(field)?.takeIf { it.isString }?.stringValue()

    companion object {
        /** 특별관 등급 코드 그룹. */
        const val HALL_GRADE_CODE = "TCSCNS_GRAD_CD"

        /** 특별관 등급 코드 중 아이맥스. */
        const val IMAX_GRADE = "03"
    }
}
