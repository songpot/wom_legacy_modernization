package com.cat.wom.credit.domain;

/** Actor taken from the authenticated session, never from a client-supplied field. */
public record Actor(String id, String name) {
}
