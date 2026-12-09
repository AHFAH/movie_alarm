package com.alarm

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class MovieAlarmApplication

fun main(args: Array<String>) {
    runApplication<MovieAlarmApplication>(*args)
}
