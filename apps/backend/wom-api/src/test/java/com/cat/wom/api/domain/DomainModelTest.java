package com.cat.wom.api.domain;

import com.cat.wom.domain.basedata.ReferenceType;
import com.cat.wom.domain.event.EventClass;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.SortDirection;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelTest {

    @Test
    void eventClassKeepsLegacyCodesAndLabels() {
        assertThat(EventClass.fromCode(-2).label()).isEqualTo("Queue");
        assertThat(EventClass.fromCode(-1).label()).isEqualTo("Process");
        assertThat(EventClass.fromCode(0).label()).isEqualTo("Success");
        assertThat(EventClass.fromCode(1).label()).isEqualTo("Error");
        assertThat(EventClass.labelOf(null)).isNull();
        assertThatThrownBy(() -> EventClass.fromCode(9)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pageRequestRejectsUnboundedSizes() {
        assertThat(PageRequest.of(null, null, null, null)).isEqualTo(
                new PageRequest(0, PageRequest.DEFAULT_SIZE, null, SortDirection.ASC));
        assertThatThrownBy(() -> PageRequest.of(0, PageRequest.MAX_SIZE + 1, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(PageRequest.of(2, 10, null, "desc").offset()).isEqualTo(20);
        assertThatThrownBy(() -> PageRequest.of(0, 10, null, "sideways"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eventSearchRejectsInvalidRangesAndClassCodes() {
        LocalDateTime now = LocalDateTime.now();
        assertThatThrownBy(() -> new EventSearchCriteria(null, null, null, null, now, now.minusDays(1), null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("toEventDate");
        assertThatThrownBy(() -> new EventSearchCriteria(null, null, null, null, null, null, 7L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventClassCode");
        assertThat(new EventSearchCriteria("  1 ", null, "", " ", null, null, null, null).normalisedEventId())
                .isEqualTo("1");
        assertThat(new EventSearchCriteria(null, null, " ", null, null, null, null, null).externalFileRecordNr())
                .isNull();
    }

    @Test
    void referenceTypeRequiresEveryLabelField() {
        assertThatThrownBy(() -> ReferenceType.create(1, " ", "A", "D"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReferenceType.create(1, "L", "A", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void menuPermissionRendersTheLegacyPermissionText() {
        MenuPermission permission = MenuPermission.of(1, "Event", 2, List.of("view", "UPDATE"));
        assertThat(permission.permissionText()).isEqualTo("View Update");
        assertThat(permission.granted()).containsExactlyInAnyOrder(Permission.VIEW, Permission.UPDATE);
    }
}
