package com.alarm.notification

/**
 * 안드로이드 알림 채널. 앱이 같은 ID로 채널을 만들어 두어야 하고, 사용자는 OS 설정에서 채널별로 소리·진동을 조절한다.
 *
 * @property highPriority FCM 높은 우선순위로 보낼지. 오픈 알림은 지연을 줄이려고 높음으로 보낸다(docs/service-intent.md).
 */
enum class PushChannel(val id: String, val highPriority: Boolean) {
    /** 회차 오픈 알림. 앱은 이 채널을 IMPORTANCE_HIGH(헤즈업 + 소리·진동)로 만든다. */
    IMAX_OPEN("imax_open", highPriority = true),

    /** 감지 서버 이상(연속 조회 실패 등) 관리자 알림. */
    ADMIN("admin", highPriority = false),
}

/** 기기에 보낼 알림 한 건. FCM 형식으로 바꾸는 일은 [FcmClient] 구현체가 맡는다. */
data class PushMessage(
    val channel: PushChannel,
    val title: String,
    val body: String,
    /** 앱이 알림을 눌렀을 때 쓸 값(영화 번호 등). FCM 데이터는 문자열만 담을 수 있다. */
    val data: Map<String, String> = emptyMap(),
)
