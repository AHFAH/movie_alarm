package com.alarm.detection.cgv

/**
 * CGV 응답 본문을 그대로 가져오는 경계.
 *
 * 응답 해석과 형식 검사는 [CgvApi]가 맡으므로, 구현체는 요청을 보내고 본문 문자열만 돌려주면 된다.
 * 실패하면 예외를 던진다. 테스트는 fixture JSON을 돌려주는 구현체를 쓴다.
 */
fun interface CgvRawSource {
    fun fetch(request: CgvRequest): String
}
