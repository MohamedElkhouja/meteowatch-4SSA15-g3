package com.meteowatch.readings.event;

import com.meteowatch.readings.model.StatutReleve;
import com.meteowatch.readings.repository.ReleveRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class StationDeactivatedListener {

    private static final Logger log = LoggerFactory.getLogger(StationDeactivatedListener.class);

    private final ReleveRepository releveRepository;

    public StationDeactivatedListener(ReleveRepository releveRepository) {
        this.releveRepository = releveRepository;
    }

    @RabbitListener(queues = "${app.messaging.queue.station-deactivated}")
    public void onStationDeactivated(StationDeactivatedEvent event) {
        long removed = releveRepository.deleteByStationIdAndStatut(
                event.stationId().toString(), StatutReleve.A_VALIDER);
        log.info("Station {} désactivée : {} relevé(s) en attente supprimé(s)",
                event.stationId(), removed);
    }
}
