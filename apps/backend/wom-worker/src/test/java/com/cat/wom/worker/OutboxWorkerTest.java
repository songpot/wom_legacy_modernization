package com.cat.wom.worker;

import com.cat.wom.application.order.RetryPolicy;
import com.cat.wom.application.port.OutboxRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxWorkerTest {

    @Test
    void claimBatchNeverExceedsParallelWorkerCapacity() {
        WorkerProperties properties = new WorkerProperties();
        properties.setBatchSize(10);
        properties.setConcurrency(1);
        OutboxRepository outbox = mock(OutboxRepository.class);
        when(outbox.claimDue(any(), eq(1), any(Instant.class), any(Duration.class), eq(5)))
                .thenReturn(List.of());
        var executor = Executors.newSingleThreadExecutor();
        var worker = new OutboxWorker(properties, outbox, mock(OutboxDispatcher.class),
                new RetryPolicy(Duration.ofSeconds(1), Duration.ofSeconds(8), 2.0, 5, 0),
                executor, new SimpleMeterRegistry());

        try {
            worker.runCycle();
            verify(outbox).claimDue(any(), eq(1), any(Instant.class), any(Duration.class), eq(5));
        } finally {
            worker.shutdown();
        }
    }
}
