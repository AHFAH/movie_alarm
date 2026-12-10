package com.alarm.notification

import com.alarm.detection.OpenAlert
import com.alarm.detection.Showtime
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PushNotifierTest {

    /** 보낸 요청을 기록하고, [failures]에 있는 토큰만 실패로 답하는 가짜 FCM. */
    private class FakeFcmClient(private val failures: Map<String, PushError> = emptyMap()) : FcmClient {
        val calls = mutableListOf<Pair<List<String>, PushMessage>>()

        override fun sendEach(tokens: List<String>, message: PushMessage): List<TokenResult> {
            calls += tokens to message
            return tokens.map { token ->
                failures[token]?.let { TokenResult.Failed(token, it) } ?: TokenResult.Sent(token, "msg-$token")
            }
        }
    }

    private val dec19 = LocalDate.of(2026, 12, 19)
    private val dec20 = LocalDate.of(2026, 12, 20)

    private fun imax(date: LocalDate, start: String) =
        Showtime("30001790", "듄-파트 3", date, "018", "IMAX관", start, "0000", "IMAX LASER 2D")

    private val alert = OpenAlert.groupByMovie(
        listOf(imax(dec20, "1000"), imax(dec19, "0700"), imax(dec19, "1005")),
    ).single()

    @Test
    fun `오픈 알림은 높은 우선순위 오픈 채널로, 알림 문구와 영화 정보를 담아 보낸다`() {
        val fcm = FakeFcmClient()

        PushNotifier(fcm).notifyOpen(alert, listOf("token-a"))

        val message = fcm.calls.single().second
        assertEquals(PushChannel.IMAX_OPEN, message.channel)
        assertTrue(message.channel.highPriority)
        assertEquals("imax_open", message.channel.id)
        assertEquals("용산 IMAX 회차 오픈", message.title)
        assertEquals("듄-파트 3 용산 IMAX 회차가 새로 열렸어요: 12/19(토) 2회, 12/20(일) 1회", message.body)
        assertEquals(
            mapOf(
                "type" to "OPEN",
                "movieNo" to "30001790",
                "movieName" to "듄-파트 3",
                "siteNo" to "0013",
                "dates" to "20261219,20261220",
            ),
            message.data,
        )
    }

    @Test
    fun `관리자 알림은 관리자 채널로 보낸다`() {
        val fcm = FakeFcmClient()

        PushNotifier(fcm).notifyAdmin("CGV 조회가 3번 연속 실패했어요", listOf("admin-token"))

        val message = fcm.calls.single().second
        assertEquals(PushChannel.ADMIN, message.channel)
        assertEquals("CGV 조회가 3번 연속 실패했어요", message.body)
        assertEquals(mapOf("type" to "ADMIN"), message.data)
    }

    @Test
    fun `만료된 토큰과 일시적 실패를 나눠 알려준다`() {
        val fcm = FakeFcmClient(mapOf("gone" to PushError.UNREGISTERED, "busy" to PushError.UNAVAILABLE))

        val report = PushNotifier(fcm).notifyOpen(alert, listOf("ok-1", "gone", "busy", "ok-2"))

        assertEquals(2, report.sentCount)
        assertEquals(setOf("gone"), report.invalidTokens)
        assertEquals(mapOf("busy" to PushError.UNAVAILABLE), report.failures)
    }

    @Test
    fun `중복과 빈 토큰은 빼고, 500개 단위로 나눠 보낸다`() {
        val fcm = FakeFcmClient()
        val tokens = (1..1200).map { "t$it" } + listOf("t1", "", " ")

        val report = PushNotifier(fcm).notifyOpen(alert, tokens)

        assertEquals(listOf(500, 500, 200), fcm.calls.map { it.first.size })
        assertEquals(1200, report.sentCount)
    }

    @Test
    fun `보낼 기기가 없으면 FCM을 부르지 않는다`() {
        val fcm = FakeFcmClient()

        val report = PushNotifier(fcm).notifyOpen(alert, emptyList())

        assertTrue(fcm.calls.isEmpty())
        assertEquals(SendReport(0, emptySet(), emptyMap()), report)
    }
}
