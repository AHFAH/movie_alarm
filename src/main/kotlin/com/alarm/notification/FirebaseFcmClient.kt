package com.alarm.notification

import com.google.firebase.messaging.AndroidConfig
import com.google.firebase.messaging.AndroidNotification
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingException
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.MulticastMessage
import com.google.firebase.messaging.Notification

/** Firebase Admin SDK로 보내는 [FcmClient]. */
class FirebaseFcmClient(private val messaging: FirebaseMessaging) : FcmClient {

    override fun sendEach(tokens: List<String>, message: PushMessage): List<TokenResult> {
        val response = try {
            messaging.sendEachForMulticast(toMulticastMessage(tokens, message))
        } catch (e: FirebaseMessagingException) {
            throw PushSendException("FCM 발송 요청 실패: ${e.messagingErrorCode ?: e.errorCode}", e)
        }
        val results = response.responses
        check(results.size == tokens.size) { "FCM 응답 수(${results.size})가 토큰 수(${tokens.size})와 다름" }
        return tokens.zip(results) { token, result ->
            if (result.isSuccessful) {
                TokenResult.Sent(token, result.messageId)
            } else {
                TokenResult.Failed(token, pushErrorOf(result.exception?.messagingErrorCode))
            }
        }
    }

    companion object {
        /**
         * FCM 메시지로 바꾼다.
         * - notification: 앱이 백그라운드여도 OS가 바로 띄운다. 채널 중요도가 높으면 헤즈업으로 뜬다.
         * - 잠금화면에도 내용을 보인다(PUBLIC).
         * - data: 앱이 알림을 눌렀을 때 CGV 앱을 열 정보.
         */
        fun toMulticastMessage(tokens: List<String>, message: PushMessage): MulticastMessage {
            val android = AndroidConfig.builder()
                .setPriority(if (message.channel.highPriority) AndroidConfig.Priority.HIGH else AndroidConfig.Priority.NORMAL)
                .setNotification(
                    AndroidNotification.builder()
                        .setChannelId(message.channel.id)
                        .setPriority(
                            if (message.channel.highPriority) AndroidNotification.Priority.HIGH else AndroidNotification.Priority.DEFAULT,
                        )
                        .setDefaultSound(true)
                        .setDefaultVibrateTimings(true)
                        .setVisibility(AndroidNotification.Visibility.PUBLIC)
                        .build(),
                )
                .build()
            return MulticastMessage.builder()
                .addAllTokens(tokens)
                .setNotification(Notification.builder().setTitle(message.title).setBody(message.body).build())
                .setAndroidConfig(android)
                .putAllData(message.data)
                .build()
        }

        fun pushErrorOf(code: MessagingErrorCode?): PushError = when (code) {
            MessagingErrorCode.UNREGISTERED -> PushError.UNREGISTERED
            MessagingErrorCode.INVALID_ARGUMENT -> PushError.INVALID_ARGUMENT
            MessagingErrorCode.QUOTA_EXCEEDED -> PushError.QUOTA_EXCEEDED
            MessagingErrorCode.UNAVAILABLE -> PushError.UNAVAILABLE
            MessagingErrorCode.INTERNAL -> PushError.INTERNAL
            MessagingErrorCode.SENDER_ID_MISMATCH -> PushError.SENDER_ID_MISMATCH
            MessagingErrorCode.THIRD_PARTY_AUTH_ERROR -> PushError.THIRD_PARTY_AUTH_ERROR
            null -> PushError.UNKNOWN
        }
    }
}
