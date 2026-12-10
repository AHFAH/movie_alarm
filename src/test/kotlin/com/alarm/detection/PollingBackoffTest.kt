package com.alarm.detection

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PollingBackoffTest {

    @Test
    fun `성공하면 기본 간격 60초`() {
        assertEquals(Duration.ofSeconds(60), PollingBackoff().onSuccess())
    }

    @Test
    fun `연속 실패하면 두 배씩 늘리고 최대 간격에서 멈춘다`() {
        val backoff = PollingBackoff()

        val delays = List(6) { backoff.onFailure().nextDelay.toMinutes() }

        assertEquals(listOf(2L, 4L, 8L, 16L, 16L, 16L), delays)
    }

    @Test
    fun `관리자 알림은 기준 횟수에 이른 한 번만`() {
        val backoff = PollingBackoff(adminAlertThreshold = 3)

        val notified = List(5) { backoff.onFailure().notifyAdmin }

        assertEquals(listOf(false, false, true, false, false), notified)
    }

    @Test
    fun `성공하면 실패 횟수가 초기화된다`() {
        val backoff = PollingBackoff(adminAlertThreshold = 2)
        backoff.onFailure()
        backoff.onSuccess()

        assertEquals(Duration.ofMinutes(2), backoff.onFailure().nextDelay)
        assertTrue(backoff.onFailure().notifyAdmin)
        assertFalse(backoff.onFailure().notifyAdmin)
    }

    @Test
    fun `60초보다 짧은 간격은 만들 수 없다`() {
        assertFailsWith<IllegalArgumentException> { PollingBackoff(baseInterval = Duration.ofSeconds(59)) }
    }
}
