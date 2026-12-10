package com.meteowatch.readings.event;

import com.meteowatch.readings.model.StatutReleve;
import com.meteowatch.readings.repository.ReleveRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class StationDeactivatedListenerTest {

    @Test
    void removesOnlyUnvalidatedReadingsForTheDeactivatedStation() {
        ReleveRepository repository = mock(ReleveRepository.class);
        StationDeactivatedListener listener = new StationDeactivatedListener(repository);

        listener.onStationDeactivated(new StationDeactivatedEvent(
                42L, "Station Nord", "Tunis", Instant.parse("2026-01-15T10:00:00Z")));

        verify(repository).deleteByStationIdAndStatut("42", StatutReleve.A_VALIDER);
    }
}
