package dev.moneytrail.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** The MoneyTrail web app: a page, and a small backend that calls our MCP server. */
@SpringBootApplication
public class MoneyTrailAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(MoneyTrailAppApplication.class, args);
    }
}
