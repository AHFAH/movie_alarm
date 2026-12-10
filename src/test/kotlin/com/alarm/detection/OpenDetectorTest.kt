package com.alarm.detection

import com.alarm.detection.cgv.CgvApi
import com.alarm.detection.cgv.CgvRequest
import com.alarm.detection.support.CgvFixtures
import com.alarm.detection.support.CgvFixtures.DUNE
import com.alarm.detection.support.FakeCgvSource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class OpenDetectorTest {

    private val seoul = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 12, 10)
    private val dec16 = LocalDate.of(2026, 12, 16)
    private val dec29 = LocalDate.of(2026, 12, 29)

    private lateinit var cgv: FakeCgvSource
    private lateinit var store: InMemoryDetectionStateStore
    private lateinit var detector: OpenDetector

    @BeforeEach
    fun setUp() {
        cgv = FakeCgvSource()
        store = InMemoryDetectionStateStore()
        detector = detectorAt(today)
    }

    private fun detectorAt(date: LocalDate) =
        OpenDetector(CgvApi(cgv), store, Clock.fixed(date.atStartOfDay(seoul).toInstant(), seoul))

    /** 듄-파트 3이 [dates]에 열려 있고, 각 날짜에 12/16과 같은 IMAX 7회가 있는 상태. */
    private fun duneOpenOn(dates: List<LocalDate>) {
        cgv.datesByMovie[DUNE] = dates
        dates.forEach {
            cgv.schedules[DUNE to it] = CgvFixtures.scheduleJson(it)
            cgv.imaxCounts[it] = 7
        }
    }

    private fun runCycle(): CycleResult = detector.runCycle(listOf(DUNE))

    private fun alertsOf(result: CycleResult): List<OpenAlert> = assertIs<CycleResult.Success>(result).alerts

    @Test
    fun `첫 조회는 기준만 저장하고 알리지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates)

        val alerts = alertsOf(runCycle())

        assertTrue(alerts.isEmpty())
        assertEquals(14 * 7, store.load().seenKeys.size)
        assertEquals(CgvFixtures.duneDates.toSet(), store.load().movieDates[DUNE])
    }

    @Test
    fun `새 날짜가 열리면 그 날짜 회차를 영화별로 묶어 알린다`() {
        duneOpenOn(CgvFixtures.duneDates - dec29)
        runCycle()

        duneOpenOn(CgvFixtures.duneDates)
        val alerts = alertsOf(runCycle())

        val alert = alerts.single()
        assertEquals(DUNE, alert.movieNo)
        assertEquals(7, alert.showtimes.size)
        assertTrue(alert.showtimes.all { it.date == dec29 })
        assertEquals("듄-파트 3 용산 IMAX 회차가 새로 열렸어요: 12/29(화) 7회", alert.message())
    }

    @Test
    fun `이미 열린 날짜에 회차가 추가되면 회차 수 변화로 잡아 알린다`() {
        duneOpenOn(CgvFixtures.duneDates)
        cgv.schedules[DUNE to dec16] = CgvFixtures.scheduleJson(dec16, withoutImaxStartTimes = setOf("2530"))
        cgv.imaxCounts[dec16] = 6
        runCycle()

        cgv.schedules[DUNE to dec16] = CgvFixtures.scheduleJson(dec16)
        cgv.imaxCounts[dec16] = 7
        val alerts = alertsOf(runCycle())

        val added = alerts.single().showtimes.single()
        assertEquals(dec16, added.date)
        assertEquals("2530", added.startTime)
        assertEquals("듄-파트 3 용산 IMAX 회차가 새로 열렸어요: 12/16(수) 1회", alerts.single().message())
    }

    @Test
    fun `회차 수가 그대로면 날짜별 상세 조회를 하지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates)
        runCycle()
        cgv.requests.clear()

        runCycle()

        assertEquals(0, cgv.scheduleRequestCount())
        assertEquals(1, cgv.requests.count { it is CgvRequest.ImaxDates })
        assertEquals(14, cgv.requests.count { it is CgvRequest.SpecialHallCounts })
    }

    @Test
    fun `같은 회차로는 다시 알리지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates - dec29)
        runCycle()
        duneOpenOn(CgvFixtures.duneDates)
        assertEquals(1, alertsOf(runCycle()).size)

        assertTrue(alertsOf(runCycle()).isEmpty())
    }

    @Test
    fun `회차가 빠졌다가 다시 생겨도 다시 알리지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates)
        runCycle()

        cgv.schedules[DUNE to dec16] = CgvFixtures.scheduleJson(dec16, withoutImaxStartTimes = setOf("2530"))
        cgv.imaxCounts[dec16] = 6
        assertTrue(alertsOf(runCycle()).isEmpty())

        cgv.schedules[DUNE to dec16] = CgvFixtures.scheduleJson(dec16)
        cgv.imaxCounts[dec16] = 7
        assertTrue(alertsOf(runCycle()).isEmpty())
    }

    @Test
    fun `조회가 실패하면 상태를 그대로 두고 다음 성공 때 오탐하지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates)
        runCycle()
        val before = store.load()

        cgv.failWhen = { it is CgvRequest.SpecialHallCounts }
        assertIs<CycleResult.Failure>(runCycle())
        assertEquals(before, store.load())

        cgv.failWhen = { false }
        assertTrue(alertsOf(runCycle()).isEmpty())
    }

    @Test
    fun `차단 페이지(HTML)가 오면 실패로 처리하고 상태를 그대로 둔다`() {
        duneOpenOn(CgvFixtures.duneDates)
        runCycle()
        val before = store.load()

        cgv.forcedBody = "<!DOCTYPE html><html><body>error</body></html>"
        val result = runCycle()

        assertIs<CycleResult.Failure>(result)
        assertEquals(before, store.load())
    }

    @Test
    fun `IMAX가 아닌 회차가 추가되면 알리지 않는다`() {
        duneOpenOn(CgvFixtures.duneDates)
        cgv.schedules[DUNE to dec16] = CgvFixtures.transformSchedule { rows ->
            rows.filter { it.get("scnsNo").stringValue() != "003" }
        }
        runCycle()

        // 4DX 회차 추가. 다른 영화 IMAX 회차 변화로 수가 바뀐 상황까지 겹쳐 상세 조회가 일어나도 알리지 않는다.
        cgv.schedules[DUNE to dec16] = CgvFixtures.scheduleJson(dec16)
        cgv.imaxCounts[dec16] = 8
        cgv.requests.clear()
        val alerts = alertsOf(runCycle())

        assertTrue(alerts.isEmpty())
        assertEquals(listOf<CgvRequest>(CgvRequest.Schedule(DUNE, dec16)), cgv.requests.filterIsInstance<CgvRequest.Schedule>())
    }

    @Test
    fun `지난 날짜의 회차와 감시를 끈 영화의 회차는 기록에서 지운다`() {
        duneOpenOn(CgvFixtures.duneDates)
        runCycle()

        detector = detectorAt(LocalDate.of(2026, 12, 17))
        detector.runCycle(listOf(DUNE))
        assertTrue(store.load().seenKeys.none { it.date == dec16 })

        detector.runCycle(emptyList())
        assertTrue(store.load().seenKeys.isEmpty())
        assertTrue(store.load().movieDates.isEmpty())
    }
}
