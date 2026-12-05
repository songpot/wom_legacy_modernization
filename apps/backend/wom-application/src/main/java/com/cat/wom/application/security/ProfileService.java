package com.cat.wom.application.security;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.MenuRepository;
import com.cat.wom.application.port.ProfileRepository;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ProfileService {

    private final ProfileRepository profiles;
    private final MenuRepository menus;
    private final PermissionService permissions;
    private final AuditService audit;

    public ProfileService(ProfileRepository profiles, MenuRepository menus, PermissionService permissions,
                          AuditService audit) {
        this.profiles = profiles;
        this.menus = menus;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResult<Profile> search(String profileName, PageRequest page) {
        permissions.require(MenuIds.PROFILE, Permission.VIEW);
        return profiles.search(profileName, page);
    }

    @Transactional(readOnly = true)
    public List<Profile> list() {
        permissions.require(MenuIds.USER, Permission.VIEW);
        return profiles.findAll();
    }

    @Transactional(readOnly = true)
    public Profile get(long profileId) {
        permissions.require(MenuIds.PROFILE, Permission.VIEW);
        return profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
    }

    @Transactional
    public Profile create(String profileName, String description) {
        permissions.require(MenuIds.PROFILE, Permission.INSERT);
        String name = profileName == null ? null : profileName.trim();
        if (name != null && profiles.existsByName(name)) {
            throw new ConflictException("profile name already exists: " + name);
        }
        Profile created = new Profile(0, profileName, description, LocalDateTime.now(), 0, List.of());
        Profile saved = profiles.save(created);
        audit.record(AuditAction.CREATE, "security", "Profile", saved.profileId(), AuditOutcome.SUCCESS, null,
                describe(saved));
        return saved;
    }

    @Transactional
    public Profile update(long profileId, String profileName, String description) {
        permissions.require(MenuIds.PROFILE, Permission.UPDATE);
        Profile current = profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
        String name = profileName == null ? null : profileName.trim();
        if (name != null && !name.equals(current.profileName()) && profiles.existsByName(name)) {
            throw new ConflictException("profile name already exists: " + name);
        }
        Profile updated = new Profile(profileId, profileName, description, LocalDateTime.now(), current.version(),
                current.permissions());
        Profile saved = profiles.save(updated);
        audit.record(AuditAction.UPDATE, "security", "Profile", profileId, AuditOutcome.SUCCESS, describe(current),
                describe(saved));
        return saved;
    }

    /** Upserts one role-grid row (menu + the four permission flags). */
    @Transactional
    public Profile assignPermissions(long profileId, long menuId, List<String> permissionNames) {
        permissions.require(MenuIds.PROFILE, Permission.UPDATE);
        Profile current = profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
        Menu menu = menus.findById(menuId).orElseThrow(() -> new NotFoundException("Menu", menuId));
        MenuPermission row = MenuPermission.of(menuId, menu.menuName(), menu.level(), permissionNames);
        profiles.replacePermissions(profileId, List.of(row));
        Profile saved = profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
        audit.record(AuditAction.UPDATE, "security", "ProfileMenuPermission", profileId + "/" + menuId,
                AuditOutcome.SUCCESS, null, "permissions=" + row.permissionText());
        return saved;
    }

    @Transactional
    public Profile removePermission(long profileId, long menuId) {
        permissions.require(MenuIds.PROFILE, Permission.DELETE);
        profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
        profiles.replacePermissions(profileId, List.of(new MenuPermission(menuId, null, 0, Set.of())));
        audit.record(AuditAction.SOFT_DELETE, "security", "ProfileMenuPermission", profileId + "/" + menuId,
                AuditOutcome.SUCCESS, "granted", "revoked");
        return profiles.findById(profileId).orElseThrow(() -> new NotFoundException("Profile", profileId));
    }

    private static String describe(Profile profile) {
        return "name=" + profile.profileName() + ", description=" + profile.description();
    }
}
