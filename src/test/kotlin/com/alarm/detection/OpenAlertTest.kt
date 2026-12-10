package com.alarm.detection

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals

class OpenAlertTest {

    private fun showtime(movieNo: String, movieName: String, date: LocalDate, start: String) =
        Showtime(movieNo, movieName, date, "018", "IMAX관", start, "0000", "IMAX LASER 2D")

    @Test
    fun `영화별로 묶고 날짜별 회차 수를 날짜 순으로 보여준다`() {
        val sat = LocalDate.of(2026, 12, 19)
        val sun = LocalDate.of(2026, 12, 20)
        val showtimes = listOf(
            showtime("B", "영화B", sat, "1000"),
            showtime("A", "영화A", sun, "1300"),
            showtime("A", "영화A", sat, "1000"),
            showtime("A", "영화A", sun, "0700"),
        )

        val alerts = OpenAlert.groupByMovie(showtimes)

        assertEquals(listOf("A", "B"), alerts.map { it.movieNo })
        assertEquals(listOf("1000", "0700", "1300"), alerts[0].showtimes.map { it.startTime })
        assertEquals("영화A 용산 IMAX 회차가 새로 열렸어요: 12/19(토) 1회, 12/20(일) 2회", alerts[0].message())
    }
}
