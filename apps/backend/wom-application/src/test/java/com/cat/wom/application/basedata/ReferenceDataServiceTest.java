package com.cat.wom.application.basedata;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.port.ReferenceTypeRepository;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.application.support.Fakes;
import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.basedata.ReferenceType;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.security.UserStatus;
import com.cat.wom.domain.shared.PageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReferenceDataServiceTest {

    private Fakes.ReferenceCodes codes;
    private Fakes.Audits audits;
    private ReferenceCodeService codeService;
    private ReferenceTypeService typeService;

    @BeforeEach
    void setUp() {
        codes = new Fakes.ReferenceCodes();
        audits = new Fakes.Audits();
        Fakes.Users users = new Fakes.Users();
        Fakes.Profiles profiles = new Fakes.Profiles();
        users.rows.add(new AppUser(1, 1L, "admin", "admin", 5L, "Super User", null, null, null,
                UserStatus.ACTIVE, LocalDateTime.now(), 0));
        profiles.rows.add(new Profile(5, "Super User", null, LocalDateTime.now(), 0,
                List.of(new MenuPermission(MenuIds.REFERENCE_TYPE, "Reference Type", 2, Set.of(Permission.values())),
                        new MenuPermission(MenuIds.REFERENCE_CODE, "Reference Code", 2, Set.of(Permission.values())))));
        PermissionService permissions = new PermissionService(users, profiles, new Fakes.Actor("admin"));
        AuditService audit = new AuditService(audits, new Fakes.Actor("admin"));
        InMemoryTypes types = new InMemoryTypes();
        typeService = new ReferenceTypeService(types, codes, permissions, audit);
        codeService = new ReferenceCodeService(codes, types, permissions, audit);
    }

    @Test
    void creatingAReferenceCodeAssignsTheNextCodeAndAudits() {
        ReferenceCode created = codeService.create(60038, "HLR Login", "HLR Login", "desc", null, true);

        assertThat(created.referenceCode()).isEqualTo(1);
        assertThat(created.enabled()).isTrue();
        assertThat(audits.entries).singleElement().satisfies(entry ->
                assertThat(entry.resourceType()).isEqualTo("ReferenceCode"));
    }

    @Test
    void disableIsSoftDeleteAndKeepsTheRow() {
        codeService.create(60038, "HLR Login", "HLR Login", null, null, true);

        ReferenceCode disabled = codeService.disable(60038, 1);

        assertThat(disabled.enabled()).isFalse();
        assertThat(codes.stored).singleElement().satisfies(row -> assertThat(row.validIndCode()).isZero());
        assertThat(audits.entries).last().satisfies(entry ->
                assertThat(entry.action().name()).isEqualTo("SOFT_DELETE"));
    }

    @Test
    void deletingAReferenceTypeThatStillOwnsCodesIsRefused() {
        codeService.create(60038, "HLR Login", "HLR Login", null, null, true);

        assertThatThrownBy(() -> typeService.delete(60038)).isInstanceOf(ConflictException.class);
    }

    @Test
    void referenceCodeSearchReturnsPagedRows() {
        codeService.create(60038, "A", "A", null, null, true);
        var page = codeService.search(60038L, null, PageRequest.of(0, 10, null, null));
        assertThat(page.items()).hasSize(1);
    }

    /** Tiny type store so the code service can verify the parent type exists. */
    static final class InMemoryTypes implements ReferenceTypeRepository {
        private final Map<Long, ReferenceType> rows = new HashMap<>();

        InMemoryTypes() {
            rows.put(60038L, new ReferenceType(60038, "GSM_NE_TYPE", "GSM NE TYPE", "desc", LocalDateTime.now(), 0));
        }

        @Override
        public com.cat.wom.domain.shared.PageResult<ReferenceType> search(String label, PageRequest page) {
            return new com.cat.wom.domain.shared.PageResult<>(List.copyOf(rows.values()), rows.size(), page.page(),
                    page.size());
        }

        @Override
        public Optional<ReferenceType> findById(long typeId) {
            return Optional.ofNullable(rows.get(typeId));
        }

        @Override
        public boolean existsByLabel(String label) {
            return rows.values().stream().anyMatch(row -> row.typeLabel().equalsIgnoreCase(label));
        }

        @Override
        public long nextTypeId() {
            return rows.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1;
        }

        @Override
        public ReferenceType save(ReferenceType type) {
            rows.put(type.typeId(), type);
            return type;
        }

        @Override
        public void delete(long typeId) {
            rows.remove(typeId);
        }
    }
}
