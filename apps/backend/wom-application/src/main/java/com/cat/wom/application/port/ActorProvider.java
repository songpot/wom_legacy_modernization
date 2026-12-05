package com.cat.wom.application.port;

/** Supplies the authenticated actor for audit and authorization. */
public interface ActorProvider {

    Actor currentActor();

    record Actor(String subject, String login) {
        public static Actor anonymous() {
            return new Actor(null, null);
        }
    }
}
