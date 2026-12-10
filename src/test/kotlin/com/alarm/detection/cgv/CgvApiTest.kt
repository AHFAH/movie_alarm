package com.alarm.detection.cgv

import com.alarm.detection.support.CgvFixtures
import com.alarm.detection.support.CgvFixtures.DUNE
import com.alarm.detection.support.CgvFixtures.IMAX_HALL
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CgvApiTest {

    private fun apiReturning(body: String) = CgvApi({ body })

    private val dec16 = LocalDate.of(2026, 12, 16)

    @Test
    fun `IMAX 날짜 목록을 읽는다`() {
        val dates = apiReturning(CgvFixtures.read("dates-30001790.json")).imaxDates(DUNE)

        assertEquals(14, dates.size)
        assertEquals(dec16, dates.min())
        assertEquals(LocalDate.of(2026, 12, 29), dates.max())
    }

    @Test
    fun `회차 응답에서 IMAX 회차만 남긴다`() {
        val showtimes = apiReturning(CgvFixtures.read("schedule-30001790-20261216.json")).imaxShowtimes(DUNE, dec16)

        assertEquals(7, showtimes.size)
        assertTrue(showtimes.all { it.hallNo == IMAX_HALL && it.date == dec16 && it.movieName == "듄-파트 3" })
        assertEquals(CgvFixtures.duneImaxStartTimes, showtimes.map { it.startTime })
        assertEquals("IMAX LASER 2D", showtimes.first().format)
    }

    @Test
    fun `다른 극장 회차는 거른다`() {
        val body = CgvFixtures.transformSchedule { rows -> rows.onEach { it.put("siteNo", "P013") } }

        assertTrue(apiReturning(body).imaxShowtimes(DUNE, dec16).isEmpty())
    }

    @Test
    fun `회차가 없는 날짜는 빈 목록`() {
        assertTrue(apiReturning(CgvFixtures.emptySchedule).imaxShowtimes(DUNE, dec16).isEmpty())
    }

    @Test
    fun `특별관 회차 수에서 아이맥스 수를 읽는다`() {
        val count = apiReturning(CgvFixtures.read("special-hall-counts-0013-20261215.json"))
            .imaxShowtimeCount(LocalDate.of(2026, 12, 15))

        assertEquals(3, count)
    }

    @Test
    fun `아이맥스 항목이 없으면 회차 수는 0`() {
        val body = """{"statusCode":0,"statusMessage":"조회 되었습니다.","data":[
            {"coCd":"A420","comCd":"TCSCNS_GRAD_CD","comCdval":"02","comCdvalNm":"4DX","schdCnt":"6"}]}"""

        assertEquals(0, apiReturning(body).imaxShowtimeCount(dec16))
    }

    @Test
    fun `JSON이 아닌 응답은 형식 오류`() {
        val html = "<!DOCTYPE html><html><body>요청을 처리할 수 없습니다</body></html>"

        assertFailsWith<CgvResponseException> { apiReturning(html).imaxDates(DUNE) }
    }

    @Test
    fun `statusCode가 0이 아니면 형식 오류`() {
        val body = """{"statusCode":-1,"statusMessage":"오류","data":null}"""

        assertFailsWith<CgvResponseException> { apiReturning(body).imaxDates(DUNE) }
    }

    @Test
    fun `필수 필드가 사라지면 형식 오류`() {
        val body = CgvFixtures.transformSchedule { rows -> rows.onEach { it.remove("scnsrtTm") } }

        assertFailsWith<CgvResponseException> { apiReturning(body).imaxShowtimes(DUNE, dec16) }
    }
}
