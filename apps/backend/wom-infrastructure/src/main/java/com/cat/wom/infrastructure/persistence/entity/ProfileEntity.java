package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(schema = "security", name = "profile")
public class ProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "profile_id")
    private Long profileId;

    @Column(name = "profile_name")
    private String profileName;

    private String description;
    private LocalDateTime lastModified;

    @Version
    private int version;

    protected ProfileEntity() {
    }

    public static ProfileEntity of(String profileName, String description, LocalDateTime lastModified) {
        ProfileEntity entity = new ProfileEntity();
        entity.profileName = profileName;
        entity.description = description;
        entity.lastModified = lastModified;
        return entity;
    }

    public void apply(String profileName, String description, LocalDateTime lastModified) {
        this.profileName = profileName;
        this.description = description;
        this.lastModified = lastModified;
    }

    public Long getProfileId() {
        return profileId;
    }

    public String getProfileName() {
        return profileName;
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
