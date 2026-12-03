package com.cat.wom.credit.domain;

/** Provenance is technical metadata, not a business attribute: it states where a row came from. */
public enum DataOrigin {
    /** Identity/name observed in the provided NORMALISED_EVENT sample; all other fields absent. */
    OBSERVED_SAMPLE,
    /** Clearly labelled synthetic technical test data. */
    SYNTHETIC,
    /** Created or edited through the POC application. */
    USER
}
