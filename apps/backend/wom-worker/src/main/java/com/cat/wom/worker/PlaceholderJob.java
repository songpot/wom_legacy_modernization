package com.cat.wom.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Placeholder scheduled job. It only logs; the approved scope does not include any
 * worker processing, event action execution or integration call.
 */
@Component
public class PlaceholderJob {

    private static final Logger log = LoggerFactory.getLogger(PlaceholderJob.class);

    @Scheduled(fixedDelayString = "${app.worker.placeholder-delay-ms:60000}", initialDelayString = "60000")
    public void run() {
        log.info("worker placeholder tick: no job is implemented in this phase");
    }
}
