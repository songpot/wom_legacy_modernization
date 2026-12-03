package com.cat.wom.credit.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Credit record aggregate. Values are preserved verbatim: no trimming, rounding, type mapping or
 * range clamping happens here because the corresponding business rules are unconfirmed.
 * customerName is nullable because the provided sample does not always carry a party name; a
 * missing name must not be replaced with an invented value.
 */
public record CreditRecord(
        Long id,
        String primaryIdentity,
        String customerName,
        String creditLimitType,
        BigDecimal autoLimit,
        BigDecimal fixLimit,
        BigDecimal tempLimit,
        LocalDate effectiveStart,
        LocalDate effectiveEnd,
        CreditStatus status,
        DataOrigin dataOrigin,
        int version,
        String createdBy,
        LocalDateTime createdAt,
        String updatedBy,
        LocalDateTime updatedAt
) {

    public CreditRecord {
        Objects.requireNonNull(primaryIdentity, "primaryIdentity");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(dataOrigin, "dataOrigin");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public CreditRecord deactivatedBy(String actor, LocalDateTime at) {
        return new CreditRecord(id, primaryIdentity, customerName, creditLimitType, autoLimit, fixLimit,
                tempLimit, effectiveStart, effectiveEnd, CreditStatus.INACTIVE, dataOrigin, version, createdBy,
                createdAt, actor, at);
    }
}
