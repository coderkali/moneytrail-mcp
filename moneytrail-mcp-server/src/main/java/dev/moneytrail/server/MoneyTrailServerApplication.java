package dev.moneytrail.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

@SpringBootApplication(scanBasePackages = "dev.moneytrail")
public class MoneyTrailServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MoneyTrailServerApplication.class, args);
    }

    /** The series' frozen "today" (1 Sep 2026, IST) so every demo and test gets the same answers. */
    @Bean
    Clock clock() {
        return Clock.fixed(Instant.parse("2026-09-01T04:30:00Z"), ZoneId.of("Asia/Kolkata"));
    }
}
