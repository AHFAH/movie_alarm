package com.alarm.notification

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Condition
import org.springframework.context.annotation.ConditionContext
import org.springframework.context.annotation.Conditional
import org.springframework.context.annotation.Configuration
import org.springframework.core.type.AnnotatedTypeMetadata

/**
 * Firebase 연결. 서비스 계정 키 파일 경로를 표준 환경변수 `GOOGLE_APPLICATION_CREDENTIALS`로만 받는다.
 * 환경변수가 없거나 비어 있으면 아무 빈도 만들지 않고 앱은 정상으로 뜬다(키 없는 개발 PC).
 */
@Configuration(proxyBeanMethods = false)
@Conditional(FirebaseConfig.CredentialsConfigured::class)
class FirebaseConfig {

    @Bean
    fun firebaseApp(): FirebaseApp =
        FirebaseApp.getApps().firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?: FirebaseApp.initializeApp(
                FirebaseOptions.builder().setCredentials(GoogleCredentials.getApplicationDefault()).build(),
            )

    @Bean
    fun fcmClient(firebaseApp: FirebaseApp): FcmClient = FirebaseFcmClient(FirebaseMessaging.getInstance(firebaseApp))

    @Bean
    fun pushNotifier(fcmClient: FcmClient): PushNotifier = PushNotifier(fcmClient)

    /** `@ConditionalOnProperty`는 빈 값도 "있음"으로 보므로, 비어 있지 않을 때만 켜지도록 직접 확인한다. */
    class CredentialsConfigured : Condition {
        override fun matches(context: ConditionContext, metadata: AnnotatedTypeMetadata): Boolean =
            !context.environment.getProperty(CREDENTIALS_ENV).isNullOrBlank()
    }

    companion object {
        const val CREDENTIALS_ENV = "GOOGLE_APPLICATION_CREDENTIALS"
    }
}
