package com.acme.supportdesk.support;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the real system Clock with a MutableClock in tests.
 * Use with @Import(TestClockConfig.class) and @Autowired MutableClock clock.
 */
@TestConfiguration
public class TestClockConfig {

    public static final Instant START = Instant.parse("2026-11-02T09:00:00Z");

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock(START);
    }
}
