package com.meteowatch.readings.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component("readingsDatabase")
public class ReadingsDatabaseHealthIndicator implements HealthIndicator {

    private final JdbcTemplate jdbcTemplate;

    public ReadingsDatabaseHealthIndicator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Health health() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (Integer.valueOf(1).equals(result)) {
                return Health.up()
                        .withDetail("database", "MySQL")
                        .withDetail("check", "SELECT 1 successful")
                        .build();
            }
            return Health.down()
                    .withDetail("database", "MySQL")
                    .withDetail("check", "Unexpected response from SELECT 1")
                    .build();
        } catch (Exception exception) {
            return Health.down(exception)
                    .withDetail("database", "MySQL")
                    .withDetail("check", "Database connection failed")
                    .build();
        }
    }
}
