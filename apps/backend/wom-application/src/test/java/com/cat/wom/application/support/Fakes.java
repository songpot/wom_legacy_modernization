package com.cat.wom.application.support;

import com.cat.wom.application.port.ActorProvider;
import com.cat.wom.application.port.AppUserRepository;
import com.cat.wom.application.port.AuditRepository;
import com.cat.wom.application.port.MenuRepository;
import com.cat.wom.application.port.NormalisedEventRepository;
import com.cat.wom.application.port.PasswordHasher;
import com.cat.wom.application.port.ProfileRepository;
import com.cat.wom.application.port.ReferenceCodeRepository;
import com.cat.wom.domain.audit.AuditEntry;
import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.event.EventDashboardRow;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.event.EventSummaryRow;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.event.SummaryCriteria;
import com.cat.wom.domain.event.SystemDashboardRow;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Minimal in-memory doubles; no framework, no database. */
public final class Fakes {

    private Fakes() {
    }

    public static NormalisedEvent event(long id, Long parentId, Long classCode, Long typeCode,
                                        LocalDateTime eventStart, BigDecimal charge) {
        return new NormalisedEvent(id, eventStart, 1L, parentId, null, "SR" + id, null, null,
                "830000000", null, null, null, null, null, eventStart, eventStart, eventStart, eventStart,
                "C_2507", classCode, typeCode, null, null, null, null, charge, null, null, null, false,
                0L, "Operation is successful");
    }

    public static final class Events implements NormalisedEventRepository {

        public final List<NormalisedEvent> rows = new ArrayList<>();
        public EventSearchCriteria lastCriteria;
        public PageRequest lastPage;

        @Override
        public PageResult<NormalisedEvent> search(EventSearchCriteria criteria, PageRequest page) {
            lastCriteria = criteria;
            lastPage = page;
            int from = (int) Math.min(page.offset(), rows.size());
            int to = Math.min(from + page.size(), rows.size());
            return new PageResult<>(rows.subList(from, to), rows.size(), page.page(), page.size());
        }

        @Override
        public Optional<NormalisedEvent> findById(long id) {
            return rows.stream().filter(row -> row.normalisedEventId() == id).findFirst();
        }

        @Override
        public List<NormalisedEvent> findChildren(long parentId) {
            return rows.stream().filter(row -> Long.valueOf(parentId).equals(row.parentNormalisedEventId())).toList();
        }

        @Override
        public List<EventSummaryRow> summarise(SummaryCriteria criteria) {
            return List.of(new EventSummaryRow(0L, 138L, null, 3));
        }

        @Override
        public List<EventDashboardRow> dashboard(SummaryCriteria criteria) {
            return List.of(new EventDashboardRow(138L, null, 0, 0, 3, 1));
        }

        @Override
        public List<SystemDashboardRow> dashboardBySystem(SummaryCriteria criteria) {
            return List.of(new SystemDashboardRow("C_2507", 0, 0, 3, 1));
        }

        @Override
        public Optional<NormalisedEvent> findLatestSuccessfulSyEvent(String aPartyId) {
            return rows.stream().filter(row -> aPartyId.equals(row.aPartyId())).findFirst();
        }
    }

    public static final class ReferenceCodes implements ReferenceCodeRepository {

        public final Map<Long, String> labels = new LinkedHashMap<>(Map.of(138L, "HLR Login", 181L, "WOM Notify"));
        public final List<ReferenceCode> stored = new ArrayList<>();

        @Override
        public PageResult<ReferenceCode> search(Long typeId, String label, PageRequest page) {
            return new PageResult<>(stored, stored.size(), page.page(), page.size());
        }

        @Override
        public Optional<ReferenceCode> find(long typeId, long code) {
            return stored.stream()
                    .filter(row -> row.referenceTypeId() == typeId && row.referenceCode() == code)
                    .findFirst();
        }

        @Override
        public List<ReferenceCode> findByType(long typeId) {
            return stored.stream().filter(row -> row.referenceTypeId() == typeId).toList();
        }

        @Override
        public ReferenceCode save(ReferenceCode referenceCode) {
            stored.removeIf(row -> row.referenceTypeId() == referenceCode.referenceTypeId()
                    && row.referenceCode() == referenceCode.referenceCode());
            stored.add(referenceCode);
            return referenceCode;
        }

        @Override
        public Map<Long, String> labels(long typeId) {
            return labels;
        }

        @Override
        public long nextCode(long typeId) {
            return stored.stream().mapToLong(ReferenceCode::referenceCode).max().orElse(0) + 1;
        }

        @Override
        public long countByType(long typeId) {
            return stored.stream().filter(row -> row.referenceTypeId() == typeId).count();
        }
    }

    public static final class Users implements AppUserRepository {
        public final List<AppUser> rows = new ArrayList<>();
        public String passwordHash;
        public long passwordUserId;

        @Override
        public PageResult<AppUser> search(String userName, Long profileId, PageRequest page) {
            return new PageResult<>(rows, rows.size(), page.page(), page.size());
        }

        @Override
        public Optional<AppUser> findById(long userId) {
            return rows.stream().filter(row -> row.userId() == userId).findFirst();
        }

        @Override
        public Optional<AppUser> findByLogin(String login) {
            return rows.stream().filter(row -> login.equals(row.loginName())).findFirst();
        }

        @Override
        public boolean existsByLogin(String login) {
            return findByLogin(login).isPresent();
        }

        @Override
        public boolean existsByOperatorId(Long operatorId) {
            return rows.stream().anyMatch(row -> operatorId != null && operatorId.equals(row.operatorId()));
        }

        @Override
        public AppUser save(AppUser user) {
            rows.add(user);
            return user;
        }

        @Override
        public void updatePasswordHash(long userId, String bcryptHash) {
            passwordUserId = userId;
            passwordHash = bcryptHash;
        }
    }

    public static final class Profiles implements ProfileRepository {
        public final List<Profile> rows = new ArrayList<>();
        public final List<MenuPermission> replaced = new ArrayList<>();

        @Override
        public PageResult<Profile> search(String name, PageRequest page) {
            return new PageResult<>(rows, rows.size(), page.page(), page.size());
        }

        @Override
        public Optional<Profile> findById(long id) {
            return rows.stream().filter(row -> row.profileId() == id).findFirst();
        }

        @Override
        public List<Profile> findAll() {
            return rows;
        }

        @Override
        public boolean existsByName(String name) {
            return rows.stream().anyMatch(row -> row.profileName().equalsIgnoreCase(name));
        }

        @Override
        public Profile save(Profile profile) {
            rows.removeIf(row -> row.profileId() == profile.profileId());
            rows.add(profile);
            return profile;
        }

        @Override
        public void replacePermissions(long profileId, List<MenuPermission> permissions) {
            replaced.addAll(permissions);
            rows.replaceAll(profile -> profile.profileId() == profileId
                    ? new Profile(profile.profileId(), profile.profileName(), profile.description(),
                            profile.lastModified(), profile.version(), permissions)
                    : profile);
        }
    }

    public static final class Menus implements MenuRepository {
        public final List<Menu> rows = new ArrayList<>();

        @Override
        public PageResult<Menu> search(String system, Integer level, String name, PageRequest page) {
            return new PageResult<>(rows, rows.size(), page.page(), page.size());
        }

        @Override
        public List<Menu> findAll() {
            return rows;
        }

        @Override
        public Optional<Menu> findById(long id) {
            return rows.stream().filter(row -> row.menuId() == id).findFirst();
        }

        @Override
        public boolean existsById(long id) {
            return findById(id).isPresent();
        }

        @Override
        public Menu save(Menu menu) {
            rows.add(menu);
            return menu;
        }

        @Override
        public void delete(long id) {
            rows.removeIf(row -> row.menuId() == id);
        }
    }

    public static final class Audits implements AuditRepository {
        public final List<AuditEntry> entries = new ArrayList<>();

        @Override
        public AuditEntry append(AuditEntry entry) {
            entries.add(entry);
            return entry;
        }
    }

    public static final class Actor implements ActorProvider {
        private final String login;

        public Actor(String login) {
            this.login = login;
        }

        @Override
        public ActorProvider.Actor currentActor() {
            return new ActorProvider.Actor(login, login);
        }
    }

    public static final class Hasher implements PasswordHasher {
        @Override
        public String hash(String rawPassword) {
            return "$2a$12$fakebcrypt" + rawPassword.hashCode();
        }
    }

    public static Profile superUser(long profileId) {
        return new Profile(profileId, "Super User", null, LocalDateTime.now(), 0, List.of());
    }
}
