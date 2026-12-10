package com.alarm.detection.cgv

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 감지에 필요한 CGV 요청. 실제 조회 구현체([CgvRawSource])는 [path]와 [params]로 요청을 만들면 된다.
 * 엔드포인트 설명은 docs/cgv-api.md 참고.
 */
sealed interface CgvRequest {
    val path: String
    val params: Map<String, String>

    /** 영화 하나의 용산 IMAX 상영 날짜 목록. */
    data class ImaxDates(val movieNo: String) : CgvRequest {
        override val path: String get() = "/api/v1/booking/searchSiteScnscYmdListByMov"
        override val params: Map<String, String>
            get() = mapOf(
                "coCd" to CO_CD,
                "siteNo" to SITE_NO,
                "movNo" to movieNo,
                "div" to "CUST_EXPO_MOVTYP_CD",
                "attrCd" to "04",
            )
    }

    /** 용산 극장의 날짜별 특별관 회차 수. 아이맥스 회차 수를 영화와 상관없이 한 번에 준다. */
    data class SpecialHallCounts(val date: LocalDate) : CgvRequest {
        override val path: String get() = "/api/v1/booking/searchSscnsSchdExistList"
        override val params: Map<String, String>
            get() = mapOf("coCd" to CO_CD, "siteNo" to SITE_NO, "scnYmd" to date.format(CGV_DATE))
    }

    /** 영화 + 날짜의 용산 전체 회차. 모든 상영 포맷이 섞여 온다. */
    data class Schedule(val movieNo: String, val date: LocalDate) : CgvRequest {
        override val path: String get() = "/api/v1/booking/searchSchByMov"
        override val params: Map<String, String>
            get() = mapOf(
                "coCd" to CO_CD,
                "siteNo" to SITE_NO,
                "scnYmd" to date.format(CGV_DATE),
                "movNo" to movieNo,
                "rtctlScopCd" to "08",
            )
    }

    companion object {
        const val CO_CD = "A420"
        const val SITE_NO = "0013"
        val CGV_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
    }
}
