package com.alarm.notification

/**
 * FCM 발송 경계. 실제 구현은 [FirebaseFcmClient], 테스트는 가짜 구현을 쓴다.
 *
 * 토큰마다 결과를 돌려준다. 결과 순서는 [tokens] 순서와 같다.
 * 요청 자체가 실패하면(인증 실패, 네트워크 등) [PushSendException]을 던진다.
 */
fun interface FcmClient {
    fun sendEach(tokens: List<String>, message: PushMessage): List<TokenResult>

    companion object {
        /** FCM 멀티캐스트 한 번에 보낼 수 있는 최대 토큰 수. */
        const val MAX_TOKENS_PER_CALL = 500
    }
}

sealed interface TokenResult {
    val token: String

    data class Sent(override val token: String, val messageId: String) : TokenResult
    data class Failed(override val token: String, val error: PushError) : TokenResult
}

/** 토큰별 실패 사유. FCM `MessagingErrorCode`와 같은 이름을 쓴다. */
enum class PushError {
    /** 앱이 지워졌거나 토큰이 만료됨. 이 토큰은 지워야 한다. */
    UNREGISTERED,
    INVALID_ARGUMENT,
    QUOTA_EXCEEDED,
    UNAVAILABLE,
    INTERNAL,
    SENDER_ID_MISMATCH,
    THIRD_PARTY_AUTH_ERROR,
    UNKNOWN,
}

class PushSendException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
