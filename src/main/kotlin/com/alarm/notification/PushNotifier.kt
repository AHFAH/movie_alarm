package com.alarm.notification

import com.alarm.detection.OpenAlert
import com.alarm.detection.cgv.CgvRequest

/**
 * 감지 결과와 관리자 알림을 기기들에 보낸다. 어느 기기에 보낼지는 호출하는 쪽이 정한다(기기 등록은 이번 범위 밖).
 */
class PushNotifier(private val client: FcmClient) {

    fun notifyOpen(alert: OpenAlert, tokens: Collection<String>): SendReport = send(tokens, openMessage(alert))

    fun notifyAdmin(text: String, tokens: Collection<String>): SendReport = send(tokens, adminMessage(text))

    private fun send(tokens: Collection<String>, message: PushMessage): SendReport {
        val targets = tokens.filter { it.isNotBlank() }.distinct()
        val results = targets.chunked(FcmClient.MAX_TOKENS_PER_CALL).flatMap { client.sendEach(it, message) }
        return SendReport.of(results)
    }

    companion object {
        fun openMessage(alert: OpenAlert): PushMessage = PushMessage(
            channel = PushChannel.IMAX_OPEN,
            title = "용산 IMAX 회차 오픈",
            body = alert.message(),
            data = mapOf(
                "type" to "OPEN",
                "movieNo" to alert.movieNo,
                "movieName" to alert.movieName,
                "siteNo" to CgvRequest.SITE_NO,
                "dates" to alert.showtimes.map { it.date }.distinct().sorted()
                    .joinToString(",") { it.format(CgvRequest.CGV_DATE) },
            ),
        )

        fun adminMessage(text: String): PushMessage = PushMessage(
            channel = PushChannel.ADMIN,
            title = "감지 서버 알림",
            body = text,
            data = mapOf("type" to "ADMIN"),
        )
    }
}

/**
 * @property invalidTokens 앱 삭제·만료로 더는 쓸 수 없는 토큰. 기기 등록 쪽에서 지운다.
 * @property failures 그 밖의 이유로 실패한 토큰. 일시적 오류일 수 있어 토큰은 남겨 둔다.
 */
data class SendReport(
    val sentCount: Int,
    val invalidTokens: Set<String>,
    val failures: Map<String, PushError>,
) {
    companion object {
        fun of(results: List<TokenResult>): SendReport {
            val failed = results.filterIsInstance<TokenResult.Failed>()
            return SendReport(
                sentCount = results.count { it is TokenResult.Sent },
                invalidTokens = failed.filter { it.error == PushError.UNREGISTERED }.map { it.token }.toSet(),
                failures = failed.filter { it.error != PushError.UNREGISTERED }.associate { it.token to it.error },
            )
        }
    }
}
