package com.alarm.detection

import java.time.Duration

/**
 * 감지 사이클 한 번과 다음 조회 시점을 묶는다. 실제 스케줄러는 [runOnce] 결과의 [RunOutcome.nextDelay]만큼 기다렸다 다시 부른다.
 * FCM 발송과 스케줄러 연결은 이번 범위 밖이다.
 */
class DetectionRunner(
    private val detector: OpenDetector,
    private val backoff: PollingBackoff,
) {

    fun runOnce(watchedMovieNos: Collection<String>): RunOutcome =
        when (val result = detector.runCycle(watchedMovieNos)) {
            is CycleResult.Success -> RunOutcome(
                alerts = result.alerts,
                nextDelay = backoff.onSuccess(),
                adminNotice = null,
            )
            is CycleResult.Failure -> {
                val decision = backoff.onFailure()
                RunOutcome(
                    alerts = emptyList(),
                    nextDelay = decision.nextDelay,
                    adminNotice = if (decision.notifyAdmin) {
                        "CGV 조회가 ${backoff.consecutiveFailures}번 연속 실패했어요: ${result.cause.message}"
                    } else {
                        null
                    },
                )
            }
        }
}

data class RunOutcome(
    val alerts: List<OpenAlert>,
    val nextDelay: Duration,
    val adminNotice: String?,
)
