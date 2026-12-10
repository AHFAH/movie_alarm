package com.alarm.detection

import com.alarm.detection.cgv.CgvApi
import com.alarm.detection.support.CgvFixtures
import com.alarm.detection.support.CgvFixtures.DUNE
import com.alarm.detection.support.FakeCgvSource
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DetectionRunnerTest {

    private val cgv = FakeCgvSource().apply {
        datesByMovie[DUNE] = CgvFixtures.duneDates
    }
    private val runner = DetectionRunner(
        OpenDetector(
            CgvApi(cgv),
            InMemoryDetectionStateStore(),
            Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneId.of("Asia/Seoul")),
        ),
        PollingBackoff(adminAlertThreshold = 3),
    )

    @Test
    fun `연속 실패 3번째에만 관리자 알림을 만들고 간격을 늘린다`() {
        cgv.forcedBody = "<html>blocked</html>"

        val outcomes = List(4) { runner.runOnce(listOf(DUNE)) }

        assertEquals(listOf(null, null), outcomes.take(2).map { it.adminNotice })
        assertNotNull(outcomes[2].adminNotice)
        assertNull(outcomes[3].adminNotice)
        assertEquals(Duration.ofMinutes(16), outcomes[3].nextDelay)
        assertTrue(outcomes.all { it.alerts.isEmpty() })
    }

    @Test
    fun `성공하면 다시 60초 간격`() {
        cgv.forcedBody = "<html>blocked</html>"
        runner.runOnce(listOf(DUNE))

        cgv.forcedBody = null
        val outcome = runner.runOnce(listOf(DUNE))

        assertEquals(Duration.ofSeconds(60), outcome.nextDelay)
        assertNull(outcome.adminNotice)
    }
}
