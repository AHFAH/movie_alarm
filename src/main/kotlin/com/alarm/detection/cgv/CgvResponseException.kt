package com.alarm.detection.cgv

/** CGV 응답이 기대한 형식이 아닐 때. 차단 페이지(HTML), 오류 상태 코드, 필드 변경 등. */
class CgvResponseException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
