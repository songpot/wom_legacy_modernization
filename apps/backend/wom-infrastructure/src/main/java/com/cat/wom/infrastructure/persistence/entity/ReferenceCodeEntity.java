package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(schema = "basedata", name = "reference_code")
@IdClass(ReferenceCodeEntity.Key.class)
public class ReferenceCodeEntity {

    @Id
    @Column(name = "reference_type_id")
    private long referenceTypeId;

    @Id
    @Column(name = "reference_code")
    private long referenceCode;

    private LocalDateTime lastModified;

    @Column(name = "code_label")
    private String codeLabel;

    private String abbreviation;
    private String description;

    @Column(name = "valid_ind_code")
    private long validIndCode;

    @Column(name = "child_reference_type_id")
    private Long childReferenceTypeId;

    @Column(name = "child_attribute_type_id")
    private Long childAttributeTypeId;

    @Version
    private int version;

    protected ReferenceCodeEntity() {
    }

    public static ReferenceCodeEntity of(long referenceTypeId, long referenceCode, String codeLabel,
                                         String abbreviation, String description, long validIndCode,
                                         Long childReferenceTypeId, Long childAttributeTypeId,
                                         LocalDateTime lastModified) {
        ReferenceCodeEntity entity = new ReferenceCodeEntity();
        entity.referenceTypeId = referenceTypeId;
        entity.referenceCode = referenceCode;
        entity.codeLabel = codeLabel;
        entity.abbreviation = abbreviation;
        entity.description = description;
        entity.validIndCode = validIndCode;
        entity.childReferenceTypeId = childReferenceTypeId;
        entity.childAttributeTypeId = childAttributeTypeId;
        entity.lastModified = lastModified;
        return entity;
    }

    public void apply(String codeLabel, String abbreviation, String description, long validIndCode,
                      Long childReferenceTypeId, Long childAttributeTypeId, LocalDateTime lastModified) {
        this.codeLabel = codeLabel;
        this.abbreviation = abbreviation;
        this.description = description;
        this.validIndCode = validIndCode;
        this.childReferenceTypeId = childReferenceTypeId;
        this.childAttributeTypeId = childAttributeTypeId;
        this.lastModified = lastModified;
    }

    public long getReferenceTypeId() {
        return referenceTypeId;
    }

    public long getReferenceCode() {
        return referenceCode;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public String getCodeLabel() {
        return codeLabel;
    }

    public String getAbbreviation() {
        return abbreviation;
    }

    public String getDescription() {
        return description;
    }

    public long getValidIndCode() {
        return validIndCode;
    }

    public Long getChildReferenceTypeId() {
        return childReferenceTypeId;
    }

    public Long getChildAttributeTypeId() {
        return childAttributeTypeId;
    }

    public int getVersion() {
        return version;
    }

    /** Composite key required by JPA for the legacy two-column primary key. */
    public static class Key implements Serializable {

        private long referenceTypeId;
        private long referenceCode;

        public Key() {
        }

        public Key(long referenceTypeId, long referenceCode) {
            this.referenceTypeId = referenceTypeId;
            this.referenceCode = referenceCode;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Key key)) {
                return false;
            }
            return referenceTypeId == key.referenceTypeId && referenceCode == key.referenceCode;
        }

        @Override
        public int hashCode() {
            return Objects.hash(referenceTypeId, referenceCode);
        }
    }
}
