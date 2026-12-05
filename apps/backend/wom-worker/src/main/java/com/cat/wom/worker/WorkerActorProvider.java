package com.cat.wom.worker;

import com.cat.wom.application.port.ActorProvider;
import org.springframework.stereotype.Component;

/** Supplies a stable technical actor for status/audit changes made by the worker. */
@Component
public class WorkerActorProvider implements ActorProvider {

    private static final Actor WORKER = new Actor("wom-worker", "wom-worker");

    @Override
    public Actor currentActor() {
        return WORKER;
    }
}
