package com.alarm.detection

import com.alarm.detection.cgv.CgvApi
import java.time.Clock
import java.time.LocalDate

/**
 * 한 번의 조회 사이클로 새로 열린 용산 IMAX 회차를 찾는다.
 *
 * 1. 영화마다 IMAX 날짜 목록을 조회한다. 이전에 없던 날짜는 상세 조회해서 새 회차로 본다.
 * 2. 감시 중인 날짜마다 용산 IMAX 회차 수(모든 영화 합계)를 조회한다.
 *    이전 사이클과 수가 다른 날짜만 영화별로 상세 조회해서 추가 회차를 찾는다.
 * 3. 처음 보는 영화는 모든 날짜를 상세 조회해 기준으로만 저장하고 알리지 않는다.
 *
 * 사이클 중 하나라도 실패하면 상태를 저장하지 않고 [CycleResult.Failure]를 돌려준다.
 * 실패를 "회차 0개"로 저장하면 다음 성공 때 모든 회차가 새 회차로 보이기 때문이다.
 *
 * 알려진 한계: 같은 날짜에서 한 회차가 빠지고 다른 회차가 생겨 수가 그대로면 추가 회차를 놓친다.
 */
class OpenDetector(
    private val api: CgvApi,
    private val store: DetectionStateStore,
    private val clock: Clock,
) {

    fun runCycle(watchedMovieNos: Collection<String>): CycleResult {
        val previous = store.load()
        val outcome = try {
            detect(previous, watchedMovieNos.toSet())
        } catch (e: Exception) {
            return CycleResult.Failure(e)
        }
        store.save(outcome.first)
        return CycleResult.Success(OpenAlert.groupByMovie(outcome.second))
    }

    private fun detect(previous: DetectionState, watched: Set<String>): Pair<DetectionState, List<Showtime>> {
        val seen = previous.seenKeys.toMutableSet()
        val newShowtimes = mutableListOf<Showtime>()
        val fetched = mutableSetOf<Pair<String, LocalDate>>()

        fun fetchDetail(movieNo: String, date: LocalDate, notify: Boolean) {
            for (showtime in api.imaxShowtimes(movieNo, date)) {
                if (seen.add(showtime.key) && notify) newShowtimes += showtime
            }
            fetched += movieNo to date
        }

        val movieDates = linkedMapOf<String, Set<LocalDate>>()
        for (movieNo in watched.sorted()) {
            val dates = api.imaxDates(movieNo)
            movieDates[movieNo] = dates
            val knownDates = previous.movieDates[movieNo]
            if (knownDates == null) {
                dates.sorted().forEach { fetchDetail(movieNo, it, notify = false) }
            } else {
                (dates - knownDates).sorted().forEach { fetchDetail(movieNo, it, notify = true) }
            }
        }

        val counts = movieDates.values.flatten().toSortedSet().associateWith { api.imaxShowtimeCount(it) }
        val changedDates = counts.filter { (date, count) ->
            previous.imaxCounts[date]?.let { it != count } ?: false
        }.keys

        for ((movieNo, dates) in movieDates) {
            if (previous.movieDates[movieNo] == null) continue
            (dates intersect changedDates).sorted()
                .filter { (movieNo to it) !in fetched }
                .forEach { fetchDetail(movieNo, it, notify = true) }
        }

        val today = LocalDate.now(clock)
        seen.removeAll { it.movieNo !in watched || it.date.isBefore(today) }

        return DetectionState(movieDates, counts, seen) to newShowtimes
    }
}

sealed interface CycleResult {
    data class Success(val alerts: List<OpenAlert>) : CycleResult
    data class Failure(val cause: Exception) : CycleResult
}
