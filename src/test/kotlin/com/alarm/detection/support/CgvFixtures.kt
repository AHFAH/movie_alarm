package com.alarm.detection.support

import com.alarm.detection.cgv.CgvRequest
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.time.LocalDate

/** src/test/resources/fixtures/cgv 의 실제 응답을 읽고, 시나리오에 맞게 조금씩 바꾼 응답을 만든다. */
object CgvFixtures {
    const val DUNE = "30001790"
    const val IMAX_HALL = "018"

    private val mapper = JsonMapper.shared()

    fun read(name: String): String =
        javaClass.getResource("/fixtures/cgv/$name")?.readText(Charsets.UTF_8)
            ?: error("fixture 없음: $name")

    /** dates-30001790.json 의 날짜(12/16~12/29, 14일). */
    val duneDates: List<LocalDate> by lazy {
        mapper.readTree(read("dates-30001790.json")).get("data").values()
            .map { LocalDate.parse(it.get("scnYmd").stringValue(), CgvRequest.CGV_DATE) }
    }

    /** 12/16 실제 응답의 IMAX 회차 시작 시각 7개. */
    val duneImaxStartTimes = listOf("0700", "1005", "1310", "1615", "1920", "2225", "2530")

    val emptySchedule: String by lazy { read("schedule-30001790-20261210-empty.json") }

    fun datesJson(dates: Collection<LocalDate>): String {
        val items = dates.sorted().joinToString(",") {
            """{"scnYmd":"${it.format(CgvRequest.CGV_DATE)}","hldyYn":"N"}"""
        }
        return """{"statusCode":0,"statusMessage":"조회 되었습니다.","data":[$items]}"""
    }

    /** special-hall-counts 실제 응답에서 아이맥스 회차 수만 바꾼다. */
    fun countsJson(imaxCount: Int): String {
        val root = mapper.readTree(read("special-hall-counts-0013-20261215.json")) as ObjectNode
        root.get("data").values().filter { it.get("comCdval").stringValue() == "03" }
            .forEach { (it as ObjectNode).put("schdCnt", imaxCount.toString()) }
        return mapper.writeValueAsString(root)
    }

    /**
     * 12/16 실제 회차 응답(IMAX 7, 4DX 2, 일반 7)의 날짜를 [date]로 바꾼다.
     * [withoutImaxStartTimes]에 있는 IMAX 회차는 뺀다(아직 열리기 전 상태를 만들 때 쓴다).
     */
    fun scheduleJson(date: LocalDate, withoutImaxStartTimes: Set<String> = emptySet()): String =
        transformSchedule { rows ->
            rows.filterNot { it.isImax() && it.get("scnsrtTm").stringValue() in withoutImaxStartTimes }
                .onEach { it.put("scnYmd", date.format(CgvRequest.CGV_DATE)) }
        }

    /** 회차 행을 마음대로 바꾼 응답. */
    fun transformSchedule(transform: (List<ObjectNode>) -> List<ObjectNode>): String {
        val root = mapper.readTree(read("schedule-30001790-20261216.json")) as ObjectNode
        val rows = root.get("data").values().map { it as ObjectNode }
        val array = mapper.createArrayNode()
        transform(rows).forEach { array.add(it) }
        root.set("data", array)
        return mapper.writeValueAsString(root)
    }

    fun ObjectNode.isImax(): Boolean = get("tcscnsGradCd").stringValue() == "03"
}
