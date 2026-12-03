package com.cat.wom.credit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_record")
public class CreditRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "primary_identity", nullable = false, length = 50)
    private String primaryIdentity;

    @Column(name = "customer_name", length = 255)
    private String customerName;

    @Column(name = "credit_limit_type", length = 50)
    private String creditLimitType;

    @Column(name = "auto_limit", precision = 17, scale = 2)
    private BigDecimal autoLimit;

    @Column(name = "fix_limit", precision = 17, scale = 2)
    private BigDecimal fixLimit;

    @Column(name = "temp_limit", precision = 17, scale = 2)
    private BigDecimal tempLimit;

    @Column(name = "effective_start")
    private LocalDate effectiveStart;

    @Column(name = "effective_end")
    private LocalDate effectiveEnd;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "data_origin", nullable = false, length = 20)
    private String dataOrigin;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    protected CreditRecordEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getPrimaryIdentity() {
        return primaryIdentity;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCreditLimitType() {
        return creditLimitType;
    }

    public BigDecimal getAutoLimit() {
        return autoLimit;
    }

    public BigDecimal getFixLimit() {
        return fixLimit;
    }

    public BigDecimal getTempLimit() {
        return tempLimit;
    }

    public LocalDate getEffectiveStart() {
        return effectiveStart;
    }

    public LocalDate getEffectiveEnd() {
        return effectiveEnd;
    }

    public String getStatus() {
        return status;
    }

    public String getDataOrigin() {
        return dataOrigin;
    }

    public int getVersion() {
        return version;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void apply(String primaryIdentity, String customerName, String creditLimitType, BigDecimal autoLimit,
            BigDecimal fixLimit, BigDecimal tempLimit, LocalDate effectiveStart, LocalDate effectiveEnd,
            String status, String dataOrigin, String createdBy, LocalDateTime createdAt, String updatedBy,
            LocalDateTime updatedAt) {
        this.primaryIdentity = primaryIdentity;
        this.customerName = customerName;
        this.creditLimitType = creditLimitType;
        this.autoLimit = autoLimit;
        this.fixLimit = fixLimit;
        this.tempLimit = tempLimit;
        this.effectiveStart = effectiveStart;
        this.effectiveEnd = effectiveEnd;
        this.status = status;
        this.dataOrigin = dataOrigin;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }
}
