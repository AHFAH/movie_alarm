package com.alarm.notification

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirebaseConfigTest {

    @Test
    fun `서비스 계정 키 환경변수가 없으면 Firebase 빈을 만들지 않고 정상으로 뜬다`() {
        ApplicationContextRunner()
            .withUserConfiguration(FirebaseConfig::class.java)
            .withPropertyValues("${FirebaseConfig.CREDENTIALS_ENV}=")
            .run { context ->
                assertNull(context.startupFailure)
                assertTrue(context.getBeanNamesForType(PushNotifier::class.java).isEmpty())
                assertTrue(context.getBeanNamesForType(FcmClient::class.java).isEmpty())
            }
    }
}
