package com.cat.wom.application.event;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.PlaceholderActionException;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.application.support.Fakes;
import com.cat.wom.domain.audit.AuditOutcome;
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

class EventActionServiceTest {

    private Fakes.Events events;
    private Fakes.Audits audits;
    private EventActionService service;

    @BeforeEach
    void setUp() {
        events = new Fakes.Events();
        audits = new Fakes.Audits();
        Fakes.Users users = new Fakes.Users();
        Fakes.Profiles profiles = new Fakes.Profiles();
        users.rows.add(new AppUser(1, 1L, "admin", "admin", 5L, "Super User", null, null, null,
                UserStatus.ACTIVE, LocalDateTime.now(), 0));
        profiles.rows.add(new Profile(5, "Super User", null, LocalDateTime.now(), 0,
                List.of(new MenuPermission(MenuIds.EVENT_INFO, "Event", 2,
                        Set.of(Permission.VIEW, Permission.UPDATE)))));
        PermissionService permissions = new PermissionService(users, profiles, new Fakes.Actor("admin"));
        AuditService auditService = new AuditService(audits, new Fakes.Actor("admin"));
        service = new EventActionService(events, permissions, auditService);
    }

    @Test
    void everyActionIsAPlaceholderThatChangesNothing() {
        events.rows.add(Fakes.event(5, null, 1L, 138L, LocalDateTime.now(), null));

        for (String action : List.of("ReOrder", "Go Next Step", "Recallback", "SY Fix")) {
            assertThatThrownBy(() -> service.requestPlaceholderAction(5, action))
                    .isInstanceOf(PlaceholderActionException.class)
                    .hasMessageContaining("placeholder");
        }
        assertThat(audits.entries).hasSize(4);
        assertThat(audits.entries).allSatisfy(entry -> assertThat(entry.outcome()).isEqualTo(AuditOutcome.PLACEHOLDER));
        assertThat(events.rows).singleElement().satisfies(event -> assertThat(event.eventClassCode()).isEqualTo(1L));
    }

    @Test
    void unknownEventIsReportedAsNotFound() {
        assertThatThrownBy(() -> service.requestPlaceholderAction(404, "ReOrder"))
                .isInstanceOf(NotFoundException.class);
    }
}
