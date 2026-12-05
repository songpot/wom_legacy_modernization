package com.cat.wom.application.security;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.support.Fakes;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.security.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserServiceTest {

    private Fakes.Users users;
    private Fakes.Audits audits;
    private Fakes.Hasher hasher;
    private UserService service;

    @BeforeEach
    void setUp() {
        users = new Fakes.Users();
        audits = new Fakes.Audits();
        hasher = new Fakes.Hasher();
        Fakes.Profiles profiles = new Fakes.Profiles();
        users.rows.add(new AppUser(1, 1L, "admin", "admin", 5L, "Super User", null, null, null,
                UserStatus.ACTIVE, LocalDateTime.now(), 0));
        profiles.rows.add(new Profile(5, "Super User", null, LocalDateTime.now(), 0,
                List.of(new MenuPermission(MenuIds.USER, "User", 2, Set.of(Permission.values())))));
        PermissionService permissions = new PermissionService(users, profiles, new Fakes.Actor("admin"));
        service = new UserService(users, profiles, permissions, hasher, new AuditService(audits, new Fakes.Actor("admin")));
    }

    @Test
    void duplicateLoginIsRefused() {
        assertThatThrownBy(() -> service.create(null, "Other", "admin", null, null, null, null, UserStatus.ACTIVE))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void passwordIsHashedAndNeverAudited() {
        service.changePassword(1, "PocOnly#123", "PocOnly#123");

        assertThat(users.passwordUserId).isEqualTo(1);
        assertThat(users.passwordHash).startsWith("$2a$12$");
        assertThat(users.passwordHash).doesNotContain("PocOnly#123");
        assertThat(audits.entries).singleElement().satisfies(entry -> {
            assertThat(entry.resourceType()).isEqualTo("User");
            assertThat(entry.beforeValue()).doesNotContain("PocOnly#123");
            assertThat(entry.afterValue()).doesNotContain("PocOnly#123");
        });
    }

    @Test
    void passwordRulesAreEnforced() {
        assertThatThrownBy(() -> service.changePassword(1, "short", "short"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("too short");
        assertThatThrownBy(() -> service.changePassword(1, "PocOnly#123", "different"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("do not match");
        assertThat(users.passwordHash).isNull();
    }

    @Test
    void inactiveUserCannotAct() {
        users.rows.get(0);
        users.rows.clear();
        users.rows.add(new AppUser(3, 3L, "viewer", "viewer.poc", 6L, "User View Only", null, null, null,
                UserStatus.INACTIVE, LocalDateTime.now(), 0));
        PermissionService permissions = new PermissionService(users, new Fakes.Profiles(), new Fakes.Actor("viewer.poc"));

        assertThatThrownBy(permissions::requireUser)
                .isInstanceOf(com.cat.wom.application.exception.AccessDeniedException.class)
                .hasMessageContaining("inactive");
    }
}
