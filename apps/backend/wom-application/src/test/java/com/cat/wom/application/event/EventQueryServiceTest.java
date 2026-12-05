package com.cat.wom.application.event;

import com.cat.wom.application.exception.AccessDeniedException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.application.support.Fakes;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.UserStatus;
import com.cat.wom.domain.shared.PageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventQueryServiceTest {

    private Fakes.Events events;
    private Fakes.Users users;
    private Fakes.Profiles profiles;
    private EventQueryService service;

    @BeforeEach
    void setUp() {
        events = new Fakes.Events();
        users = new Fakes.Users();
        profiles = new Fakes.Profiles();
        users.rows.add(new AppUser(1, 1L, "admin", "admin", 5L, "Super User", null, null, null,
                UserStatus.ACTIVE, LocalDateTime.now(), 0));
        profiles.rows.add(new Profile(5, "Super User", null, LocalDateTime.now(), 0,
                List.of(new MenuPermission(MenuIds.EVENT_INFO, "Event", 2, Set.of(Permission.VIEW)),
                        new MenuPermission(MenuIds.EVENT_SUMMARY, "Event Summary", 2, Set.of(Permission.VIEW)),
                        new MenuPermission(MenuIds.EVENT_DASHBOARD, "Event Dashboard", 2, Set.of(Permission.VIEW)),
                        new MenuPermission(MenuIds.EVENT_DASHBOARD_BY_SYSTEM, "By System", 2, Set.of(Permission.VIEW)),
                        new MenuPermission(MenuIds.SY_INFO, "SY Info", 2, Set.of(Permission.VIEW)))));
        PermissionService permissions = new PermissionService(users, profiles, new Fakes.Actor("admin"));
        service = new EventQueryService(events, new Fakes.ReferenceCodes(), permissions);
    }

    @Test
    void searchIsPagedAndUsesTheGivenCriteria() {
        events.rows.add(Fakes.event(1, null, 0L, 138L, LocalDateTime.of(2026, 6, 5, 10, 0), new BigDecimal("10.5")));
        events.rows.add(Fakes.event(2, 1L, 1L, 138L, LocalDateTime.of(2026, 6, 5, 11, 0), null));

        var result = service.search(EventSearchCriteria.empty(), PageRequest.of(0, 10, "eventStartDate", "desc"));

        assertThat(result.total()).isEqualTo(2);
        assertThat(result.items()).hasSize(2);
        assertThat(events.lastPage.direction()).isEqualTo(com.cat.wom.domain.shared.SortDirection.DESC);
    }

    @Test
    void detailIsReadOnlyAndMissingIdIsNotFound() {
        events.rows.add(Fakes.event(7, null, 0L, 138L, LocalDateTime.now(), null));

        assertThat(service.detail(7).detailReadOnly()).isTrue();
        assertThatThrownBy(() -> service.detail(99)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void historyReturnsChildEventsOnly() {
        events.rows.add(Fakes.event(10, null, 0L, 138L, LocalDateTime.now(), null));
        events.rows.add(Fakes.event(11, 10L, 1L, 138L, LocalDateTime.now(), null));

        assertThat(service.history(10)).extracting("normalisedEventId").containsExactly(11L);
    }

    @Test
    void summaryAndDashboardResolveLabelsFromReferenceCodes() {
        assertThat(service.summary(com.cat.wom.domain.event.SummaryCriteria.empty()))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.eventClassLabel()).isEqualTo("Success");
                    assertThat(row.eventTypeLabel()).isEqualTo("HLR Login");
                });
        assertThat(service.dashboard(com.cat.wom.domain.event.SummaryCriteria.empty()))
                .singleElement()
                .satisfies(row -> assertThat(row.eventTypeLabel()).isEqualTo("HLR Login"));
    }

    @Test
    void syInfoRequiresPartyIdAndReturnsNotFoundForUnknownParty() {
        assertThatThrownBy(() -> service.syInfo(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.syInfo("999")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void userWithoutTheMenuPermissionIsDenied() {
        users.rows.clear();
        users.rows.add(new AppUser(2, 2L, "viewer", "viewer", 6L, "User View Only", null, null, null,
                UserStatus.ACTIVE, LocalDateTime.now(), 0));
        profiles.rows.clear();
        profiles.rows.add(new Profile(6, "User View Only", null, LocalDateTime.now(), 0,
                List.of(new MenuPermission(MenuIds.EVENT_INFO, "Event", 2, Set.of(Permission.VIEW)))));
        PermissionService denied = new PermissionService(users, profiles, new Fakes.Actor("nobody"));
        EventQueryService deniedService = new EventQueryService(events, new Fakes.ReferenceCodes(), denied);

        assertThatThrownBy(() -> deniedService.search(EventSearchCriteria.empty(), PageRequest.of(0, 10, null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }
}
