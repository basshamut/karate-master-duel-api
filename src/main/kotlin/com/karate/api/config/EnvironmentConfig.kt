package com.karate.api.config

import io.github.cdimascio.dotenv.Dotenv
import org.springframework.boot.SpringApplication
import org.springframework.context.ApplicationContextInitializer
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.core.Ordered
import org.springframework.core.env.MapPropertySource

class DotEnvInitializer : ApplicationContextInitializer<ConfigurableApplicationContext>, Ordered {
	override fun initialize(applicationContext: ConfigurableApplicationContext) {
		val dotenv = Dotenv.configure()
			.ignoreIfMissing()
			.load()
		
		val dotenvMap = dotenv.entries().associate { it.key to it.value }
		val propertySource = MapPropertySource("dotenv", dotenvMap)
		applicationContext.environment.propertySources.addFirst(propertySource)
	}

	override fun getOrder(): Int {
		return Ordered.HIGHEST_PRECEDENCE
	}
}
