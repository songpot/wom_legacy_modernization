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
@Table(schema = "security", name = "app_user")
public class AppUserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "user_name")
    private String userName;

    @Column(name = "login_name")
    private String loginName;

    @Column(name = "profile_id")
    private Long profileId;

    private String phoneWork;
    private String phoneMobile;
    private String email;
    private String status;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "external_subject")
    private String externalSubject;

    private LocalDateTime lastModified;

    @Version
    private int version;

    protected AppUserEntity() {
    }

    public static AppUserEntity of(Long operatorId, String userName, String loginName, Long profileId,
                                   String phoneWork, String phoneMobile, String email, String status,
                                   LocalDateTime lastModified) {
        AppUserEntity entity = new AppUserEntity();
        entity.operatorId = operatorId;
        entity.apply(userName, loginName, profileId, phoneWork, phoneMobile, email, status, lastModified);
        return entity;
    }

    public void apply(String userName, String loginName, Long profileId, String phoneWork, String phoneMobile,
                      String email, String status, LocalDateTime lastModified) {
        this.userName = userName;
        this.loginName = loginName;
        this.profileId = profileId;
        this.phoneWork = phoneWork;
        this.phoneMobile = phoneMobile;
        this.email = email;
        this.status = status;
        this.lastModified = lastModified;
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public String getUserName() {
        return userName;
    }

    public String getLoginName() {
        return loginName;
    }

    public Long getProfileId() {
        return profileId;
    }

    public String getPhoneWork() {
        return phoneWork;
    }

    public String getPhoneMobile() {
        return phoneMobile;
    }

    public String getEmail() {
        return email;
    }

    public String getStatus() {
        return status;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getExternalSubject() {
        return externalSubject;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public int getVersion() {
        return version;
    }
}
