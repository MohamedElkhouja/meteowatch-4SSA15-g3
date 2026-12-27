package com.meteowatch.readings.health;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReadingsDatabaseHealthIndicatorTest {

    @Test
    void reportsUpWhenMongoPingSucceeds() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(mongoTemplate.executeCommand(any(Document.class))).thenReturn(new Document("ok", 1.0));

        var health = new ReadingsDatabaseHealthIndicator(mongoTemplate).health();

        assertEquals("UP", health.getStatus().getCode());
        assertEquals("MongoDB", health.getDetails().get("database"));
    }

    @Test
    void reportsDownWhenMongoPingFails() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(mongoTemplate.executeCommand(any(Document.class)))
                .thenThrow(new DataAccessResourceFailureException("MongoDB unavailable"));

        var health = new ReadingsDatabaseHealthIndicator(mongoTemplate).health();

        assertEquals("DOWN", health.getStatus().getCode());
    }
}
