package com.alarm.detection

import java.time.LocalDate

/**
 * 회차를 구분하는 키.
 *
 * `scnSseq`(회차 순번)는 상영관의 하루 전체 순번이라 다른 영화 회차가 끼어들면 바뀔 수 있어 쓰지 않는다.
 * 근거: docs/fixtures.md
 */
data class ShowtimeKey(
    val movieNo: String,
    val date: LocalDate,
    val hallNo: String,
    /** CGV 표기 그대로(HHmm). 자정을 넘긴 회차는 "2530"처럼 24시를 넘긴다. */
    val startTime: String,
)

/** 용산 IMAX 회차 하나. */
data class Showtime(
    val movieNo: String,
    val movieName: String,
    val date: LocalDate,
    val hallNo: String,
    val hallName: String,
    val startTime: String,
    val endTime: String,
    val format: String,
) {
    val key: ShowtimeKey get() = ShowtimeKey(movieNo, date, hallNo, startTime)
}
