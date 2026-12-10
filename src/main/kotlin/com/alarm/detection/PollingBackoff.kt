package com.alarm.detection

import java.time.Duration

/**
 * 다음 조회까지 기다릴 시간을 정한다.
 *
 * 성공하면 기본 간격(최소 60초), 실패가 이어지면 두 배씩 늘려 [maxInterval]에서 멈춘다.
 * 차단당했을 때 더 자주 두드리지 않기 위해서다. 연속 실패가 [adminAlertThreshold]번째에 이르면
 * 관리자 알림을 한 번만 요청한다.
 */
class PollingBackoff(
    private val baseInterval: Duration = MIN_INTERVAL,
    private val maxInterval: Duration = Duration.ofMinutes(16),
    private val adminAlertThreshold: Int = 3,
) {
    init {
        require(baseInterval >= MIN_INTERVAL) { "조회 간격은 최소 60초: $baseInterval" }
        require(maxInterval >= baseInterval) { "maxInterval은 baseInterval 이상이어야 함" }
        require(adminAlertThreshold >= 1) { "adminAlertThreshold는 1 이상이어야 함" }
    }

    var consecutiveFailures: Int = 0
        private set

    fun onSuccess(): Duration {
        consecutiveFailures = 0
        return baseInterval
    }

    fun onFailure(): FailureDecision {
        consecutiveFailures++
        var delay = baseInterval
        repeat(consecutiveFailures) {
            delay = if (delay.multipliedBy(2) > maxInterval) maxInterval else delay.multipliedBy(2)
        }
        return FailureDecision(nextDelay = delay, notifyAdmin = consecutiveFailures == adminAlertThreshold)
    }

    data class FailureDecision(val nextDelay: Duration, val notifyAdmin: Boolean)

    companion object {
        val MIN_INTERVAL: Duration = Duration.ofSeconds(60)
    }
}
