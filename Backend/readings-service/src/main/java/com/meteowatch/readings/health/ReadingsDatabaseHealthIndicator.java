package com.meteowatch.readings.health;

import org.bson.Document;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component("readingsDatabase")
public class ReadingsDatabaseHealthIndicator implements HealthIndicator {

    private final MongoTemplate mongoTemplate;

    public ReadingsDatabaseHealthIndicator(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Health health() {
        try {
            Document result = mongoTemplate.executeCommand(new Document("ping", 1));
            Object ok = result.get("ok");
            if (ok instanceof Number response && response.doubleValue() == 1.0) {
                return Health.up()
                        .withDetail("database", "MongoDB")
                        .withDetail("check", "ping successful")
                        .build();
            }
            return Health.down()
                    .withDetail("database", "MongoDB")
                    .withDetail("check", "Unexpected response from ping")
                    .build();
        } catch (DataAccessException exception) {
            return Health.down(exception)
                    .withDetail("database", "MongoDB")
                    .withDetail("check", "Database connection failed")
                    .build();
        }
    }
}
