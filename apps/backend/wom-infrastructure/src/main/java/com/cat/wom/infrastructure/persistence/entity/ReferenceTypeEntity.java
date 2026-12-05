package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(schema = "basedata", name = "reference_type")
public class ReferenceTypeEntity {

    @Id
    @Column(name = "type_id")
    private long typeId;

    @Column(name = "type_label")
    private String typeLabel;

    private String abbreviation;
    private String description;
    private LocalDateTime lastModified;

    @Version
    private int version;

    protected ReferenceTypeEntity() {
    }

    public static ReferenceTypeEntity of(long typeId, String typeLabel, String abbreviation, String description,
                                         LocalDateTime lastModified) {
        ReferenceTypeEntity entity = new ReferenceTypeEntity();
        entity.typeId = typeId;
        entity.typeLabel = typeLabel;
        entity.abbreviation = abbreviation;
        entity.description = description;
        entity.lastModified = lastModified;
        return entity;
    }

    public void apply(String typeLabel, String abbreviation, String description, LocalDateTime lastModified) {
        this.typeLabel = typeLabel;
        this.abbreviation = abbreviation;
        this.description = description;
        this.lastModified = lastModified;
    }

    public long getTypeId() {
        return typeId;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public String getAbbreviation() {
        return abbreviation;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public int getVersion() {
        return version;
    }
}
