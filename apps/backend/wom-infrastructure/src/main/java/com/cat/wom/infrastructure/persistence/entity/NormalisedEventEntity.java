package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Read-only mapping of the imported SIT event rows. Columns that are ALL NULL in
 * the approved dump, and the BLOB, are deliberately not mapped here; the adapter
 * reads the BLOB presence flag separately.
 */
@Entity
@Table(schema = "event", name = "normalised_event")
public class NormalisedEventEntity {

    @Id
    @Column(name = "normalised_event_id")
    private long normalisedEventId;

    private LocalDateTime lastModified;
    private Long normalisedEventTypeId;
    private Long parentNormalisedEventId;
    private BigDecimal fileRecordNr;
    private String externalFileRecordNr;
    private Long originalFileRecordNr;
    private Long reprocessedCount;
    private String aPartyId;
    private String aPartyNetworkId;
    private String aPartyName;
    private String bPartyId;
    private String bPartyNetworkId;
    private String cPartyId;
    private LocalDateTime switchStartDate;
    private LocalDateTime chargeStartDate;
    private LocalDateTime periodStartDate;
    private LocalDateTime periodEndDate;
    private String eventSource;
    private Long eventClassCode;
    private Long eventTypeCode;
    private Long eventSubTypeCode;
    private BigDecimal duration;
    private BigDecimal volume;
    private Long pulses;
    private BigDecimal charge;
    private String rateBand;

    @Column(name = "general_1")
    private String general1;

    @Column(name = "general_19")
    private String general19;
    private long errorMessageId;
    private String errorMessage;

    protected NormalisedEventEntity() {
    }

    public long getNormalisedEventId() {
        return normalisedEventId;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public Long getNormalisedEventTypeId() {
        return normalisedEventTypeId;
    }

    public Long getParentNormalisedEventId() {
        return parentNormalisedEventId;
    }

    public BigDecimal getFileRecordNr() {
        return fileRecordNr;
    }

    public String getExternalFileRecordNr() {
        return externalFileRecordNr;
    }

    public Long getOriginalFileRecordNr() {
        return originalFileRecordNr;
    }

    public Long getReprocessedCount() {
        return reprocessedCount;
    }

    public String getAPartyId() {
        return aPartyId;
    }

    public String getAPartyNetworkId() {
        return aPartyNetworkId;
    }

    public String getAPartyName() {
        return aPartyName;
    }

    public String getBPartyId() {
        return bPartyId;
    }

    public String getBPartyNetworkId() {
        return bPartyNetworkId;
    }

    public String getCPartyId() {
        return cPartyId;
    }

    public LocalDateTime getSwitchStartDate() {
        return switchStartDate;
    }

    public LocalDateTime getChargeStartDate() {
        return chargeStartDate;
    }

    public LocalDateTime getPeriodStartDate() {
        return periodStartDate;
    }

    public LocalDateTime getPeriodEndDate() {
        return periodEndDate;
    }

    public String getEventSource() {
        return eventSource;
    }

    public Long getEventClassCode() {
        return eventClassCode;
    }

    public Long getEventTypeCode() {
        return eventTypeCode;
    }

    public Long getEventSubTypeCode() {
        return eventSubTypeCode;
    }

    public BigDecimal getDuration() {
        return duration;
    }

    public BigDecimal getVolume() {
        return volume;
    }

    public Long getPulses() {
        return pulses;
    }

    public BigDecimal getCharge() {
        return charge;
    }

    public String getRateBand() {
        return rateBand;
    }

    public String getGeneral1() {
        return general1;
    }

    public String getGeneral19() {
        return general19;
    }

    public long getErrorMessageId() {
        return errorMessageId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
