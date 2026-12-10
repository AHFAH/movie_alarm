package com.alarm.detection.support

import com.alarm.detection.cgv.CgvRawSource
import com.alarm.detection.cgv.CgvRequest
import java.time.LocalDate

/**
 * fixture 기반 가짜 CGV. 테스트가 날짜·회차·회차 수를 바꿔 가며 "오픈"을 재현한다.
 * 등록되지 않은 날짜의 회차는 빈 응답, 회차 수는 0으로 답한다.
 */
class FakeCgvSource : CgvRawSource {
    val requests = mutableListOf<CgvRequest>()

    val datesByMovie = mutableMapOf<String, List<LocalDate>>()
    val schedules = mutableMapOf<Pair<String, LocalDate>, String>()
    val imaxCounts = mutableMapOf<LocalDate, Int>()

    /** null이 아니면 모든 요청에 이 본문을 돌려준다(차단 페이지 흉내). */
    var forcedBody: String? = null

    /** true를 돌려주는 요청은 예외를 던진다(네트워크 오류 흉내). */
    var failWhen: (CgvRequest) -> Boolean = { false }

    override fun fetch(request: CgvRequest): String {
        requests += request
        if (failWhen(request)) throw IllegalStateException("연결 실패: ${request.path}")
        forcedBody?.let { return it }
        return when (request) {
            is CgvRequest.ImaxDates -> CgvFixtures.datesJson(datesByMovie[request.movieNo].orEmpty())
            is CgvRequest.SpecialHallCounts -> CgvFixtures.countsJson(imaxCounts[request.date] ?: 0)
            is CgvRequest.Schedule -> schedules[request.movieNo to request.date] ?: CgvFixtures.emptySchedule
        }
    }

    fun scheduleRequestCount(): Int = requests.count { it is CgvRequest.Schedule }
}
