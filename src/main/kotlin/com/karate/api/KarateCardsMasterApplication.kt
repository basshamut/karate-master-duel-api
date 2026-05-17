package com.karate.api

import io.github.cdimascio.dotenv.Dotenv
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class KarateCardsMasterApplication

fun main(args: Array<String>) {
	// Load .env file and set as default properties
	val dotenv = Dotenv.configure()
		.ignoreIfMissing()
		.load()
	
	val envProperties = dotenv.entries().associate { it.key to it.value }
	
	runApplication<KarateCardsMasterApplication>(*args) {
		setDefaultProperties(envProperties)
	}
}
