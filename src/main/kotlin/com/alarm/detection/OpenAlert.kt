package com.alarm.detection

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** 한 사이클에서 영화 하나에 새로 열린 IMAX 회차를 묶은 알림. */
data class OpenAlert(
    val movieNo: String,
    val movieName: String,
    val showtimes: List<Showtime>,
) {
    /** 예: "듄-파트 3 용산 IMAX 회차가 새로 열렸어요: 12/20(토) 3회, 12/21(일) 4회" */
    fun message(): String {
        val byDate = showtimes.groupBy { it.date }.toSortedMap()
        val summary = byDate.entries.joinToString(", ") { (date, list) -> "${formatDate(date)} ${list.size}회" }
        return "$movieName 용산 IMAX 회차가 새로 열렸어요: $summary"
    }

    private fun formatDate(date: LocalDate): String =
        "${date.format(MONTH_DAY)}(${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)})"

    companion object {
        private val MONTH_DAY = DateTimeFormatter.ofPattern("M/d")

        /** 새 회차 목록을 영화별 알림으로 묶는다. 회차는 날짜, 시작 시각 순으로 정렬한다. */
        fun groupByMovie(showtimes: List<Showtime>): List<OpenAlert> =
            showtimes.groupBy { it.movieNo }.map { (movieNo, list) ->
                OpenAlert(
                    movieNo = movieNo,
                    movieName = list.first().movieName,
                    showtimes = list.sortedWith(compareBy({ it.date }, { it.startTime }, { it.hallNo })),
                )
            }.sortedBy { it.movieNo }
    }
}
