package com.healthrec

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class HealthRecommenderApplication

fun main(args: Array<String>) {
    runApplication<HealthRecommenderApplication>(*args)
}
