package com.alarm.detection

import java.time.LocalDate

/**
 * 이전 조회에서 본 것. 한 사이클이 모두 성공했을 때만 통째로 바뀐다.
 *
 * @property movieDates 감시 중인 영화별 IMAX 상영 날짜. 여기 없는 영화는 다음 조회가 첫 조회(기준 저장)다.
 * @property imaxCounts 날짜별 용산 IMAX 회차 수(모든 영화 합계). 추가 회차 신호로 쓴다.
 * @property seenKeys 지금까지 본 회차. 여기 없는 회차만 새 회차로 알린다.
 */
data class DetectionState(
    val movieDates: Map<String, Set<LocalDate>> = emptyMap(),
    val imaxCounts: Map<LocalDate, Int> = emptyMap(),
    val seenKeys: Set<ShowtimeKey> = emptySet(),
)

interface DetectionStateStore {
    fun load(): DetectionState
    fun save(state: DetectionState)
}

/** DB를 정하기 전까지 쓰는 메모리 저장소. 재시작하면 기준을 다시 잡는다(첫 조회는 알림 없음). */
class InMemoryDetectionStateStore : DetectionStateStore {
    @Volatile
    private var state = DetectionState()

    override fun load(): DetectionState = state

    override fun save(state: DetectionState) {
        this.state = state
    }
}
