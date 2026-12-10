package com.alarm.notification

import com.google.firebase.messaging.MessagingErrorCode
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * 실제 Firebase는 부르지 않는다. SDK의 메시지 검증을 통과하는지와 오류 코드 변환만 확인한다.
 * (SDK 메시지 객체는 필드를 읽을 수 없어 우선순위·채널 값 자체는 [PushNotifierTest]에서 확인한다.)
 */
class FirebaseFcmClientTest {

    private val message = PushNotifier.adminMessage("테스트").copy(data = mapOf("type" to "ADMIN", "movieNo" to "30001790"))

    @Test
    fun `높은 우선순위와 보통 우선순위 메시지 모두 SDK 검증을 통과한다`() {
        FirebaseFcmClient.toMulticastMessage(listOf("token-a", "token-b"), message.copy(channel = PushChannel.IMAX_OPEN))
        FirebaseFcmClient.toMulticastMessage(listOf("token-a"), message.copy(channel = PushChannel.ADMIN))
    }

    @Test
    fun `토큰은 한 번에 500개까지만 담을 수 있다`() {
        FirebaseFcmClient.toMulticastMessage((1..500).map { "t$it" }, message)

        assertFailsWith<IllegalArgumentException> {
            FirebaseFcmClient.toMulticastMessage((1..501).map { "t$it" }, message)
        }
    }

    @Test
    fun `FCM 오류 코드를 같은 이름의 실패 사유로 바꾼다`() {
        MessagingErrorCode.entries.forEach {
            assertEquals(it.name, FirebaseFcmClient.pushErrorOf(it).name)
        }
        assertEquals(PushError.UNKNOWN, FirebaseFcmClient.pushErrorOf(null))
    }
}
