package com.cat.wom.application.security;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.port.AppUserRepository;
import com.cat.wom.application.port.PasswordHasher;
import com.cat.wom.application.port.ProfileRepository;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.security.UserStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AppUserRepository users;
    private final ProfileRepository profiles;
    private final PermissionService permissions;
    private final PasswordHasher hasher;
    private final AuditService audit;

    public UserService(AppUserRepository users, ProfileRepository profiles, PermissionService permissions,
                       PasswordHasher hasher, AuditService audit) {
        this.users = users;
        this.profiles = profiles;
        this.permissions = permissions;
        this.hasher = hasher;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResult<AppUser> search(String userName, Long profileId, PageRequest page) {
        permissions.require(MenuIds.USER, Permission.VIEW);
        return users.search(userName, profileId, page);
    }

    @Transactional(readOnly = true)
    public AppUser get(long userId) {
        permissions.require(MenuIds.USER, Permission.VIEW);
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
    }

    @Transactional
    public AppUser create(Long operatorId, String userName, String loginName, Long profileId, String phoneWork,
                          String phoneMobile, String email, UserStatus status) {
        permissions.require(MenuIds.USER, Permission.INSERT);
        String login = loginName == null ? null : loginName.trim();
        if (login != null && users.existsByLogin(login)) {
            throw new ConflictException("login name already exists: " + login);
        }
        if (operatorId != null && users.existsByOperatorId(operatorId)) {
            throw new ConflictException("operator id already exists: " + operatorId);
        }
        Profile profile = requireProfile(profileId);
        AppUser created = new AppUser(0, operatorId, userName, login, profileId,
                profile == null ? null : profile.profileName(), phoneWork, phoneMobile, email,
                status == null ? UserStatus.ACTIVE : status, LocalDateTime.now(), 0);
        AppUser saved = users.save(created);
        audit.record(AuditAction.CREATE, "security", "User", saved.userId(), AuditOutcome.SUCCESS, null, describe(saved));
        return saved;
    }

    @Transactional
    public AppUser update(long userId, Long operatorId, String userName, String loginName, Long profileId,
                          String phoneWork, String phoneMobile, String email, UserStatus status) {
        permissions.require(MenuIds.USER, Permission.UPDATE);
        AppUser current = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        String login = loginName == null ? null : loginName.trim();
        if (login != null && !login.equals(current.loginName()) && users.existsByLogin(login)) {
            throw new ConflictException("login name already exists: " + login);
        }
        if (operatorId != null && !operatorId.equals(current.operatorId()) && users.existsByOperatorId(operatorId)) {
            throw new ConflictException("operator id already exists: " + operatorId);
        }
        Profile profile = requireProfile(profileId);
        AppUser updated = new AppUser(userId, operatorId, userName, login, profileId,
                profile == null ? null : profile.profileName(), phoneWork, phoneMobile, email,
                status == null ? current.status() : status, LocalDateTime.now(), current.version());
        AppUser saved = users.save(updated);
        audit.record(AuditAction.UPDATE, "security", "User", userId, AuditOutcome.SUCCESS, describe(current), describe(saved));
        return saved;
    }

    /**
     * Stores a BCrypt hash only. The password never appears in the audit trail and
     * no legacy hash is imported or reused.
     */
    @Transactional
    public void changePassword(long userId, String password, String confirmPassword) {
        permissions.require(MenuIds.USER, Permission.UPDATE);
        AppUser current = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (password == null || password.isBlank()) {
            throw new ValidationException("password is required", Map.of("password", "password is required"));
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("password is too short",
                    Map.of("password", "password must be at least " + MIN_PASSWORD_LENGTH + " characters"));
        }
        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new ValidationException("passwords do not match",
                    Map.of("confirmPassword", "confirm password must equal password"));
        }
        users.updatePasswordHash(userId, hasher.hash(password));
        audit.record(AuditAction.PASSWORD_CHANGE, "security", "User", userId, AuditOutcome.SUCCESS,
                "login=" + current.loginName(), "passwordHash=BCrypt (value not recorded)");
    }

    private Profile requireProfile(Long profileId) {
        if (profileId == null) {
            return null;
        }
        return profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
    }

    private static String describe(AppUser user) {
        return "login=" + user.loginName() + ", status=" + user.status() + ", profile=" + user.profileId();
    }
}
