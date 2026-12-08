package com.acme.supportdesk.common;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Single source of "now" for the whole application.
 *
 * Never call Instant.now() / LocalDateTime.now() directly in business code -
 * inject this Clock instead, so tests can pin or advance time.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
