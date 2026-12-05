package com.cat.wom.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end UI API test against a real PostgreSQL POC database whose schema is
 * created by Flyway from an empty database (proves the migrations work).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UiApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @BeforeEach
    void setUpMockMvc() {
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new com.cat.wom.api.web.CorrelationIdFilter())
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        seedEvents();
    }

    void seedEvents() {
        insertEvent(1001L, null, "SR26120300134620000-00", "830000000", null, null, "2026-11-01 10:00:00", 0, 138L,
                10, "0", "Operation is successful");
        insertEvent(1002L, 1001L, "SR26120300134620001-00", "830000001", "830068001", null, "2026-11-02 11:00:00", 1,
                138L, 20, "1", "ERR3001:Subscriber not defined");
        insertEvent(1003L, 1001L, "1750000032943008", "830000002", null, "830068002", "2026-11-03 12:00:00", 0, 181L,
                30, "0", "SUCCESS0002:Already existed, not changed");
    }

    private void insertEvent(long id, Long parentId, String externalFileRecordNr, String aPartyId, String bPartyId,
                             String cPartyId, String eventStart, int eventClass, long eventType, long charge,
                             String errorMessageId, String errorMessage) {
        jdbc.update("""
                insert into event.normalised_event
                    (normalised_event_id, last_modified, normalised_event_type_id, parent_normalised_event_id,
                     external_file_record_nr, a_party_id, b_party_id, c_party_id, charge_start_date,
                     period_start_date, period_end_date, event_source, event_class_code, event_type_code,
                     charge, error_message_id, error_message)
                values (?, current_timestamp, 1, ?, ?, ?, ?, ?, ?::timestamp, ?::timestamp, ?::timestamp,
                        'C_2507', ?, ?, ?, ?, ?)
                """, id, parentId, externalFileRecordNr, aPartyId, bPartyId, cPartyId, eventStart, eventStart,
                eventStart, eventClass, eventType, charge, Long.parseLong(errorMessageId), errorMessage);
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mvc.perform(get("/api/ui/v1/events")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin")
    void searchIsPagedAndCarriesACorrelationId() throws Exception {
        mvc.perform(get("/api/ui/v1/events").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].eventClass").exists());
    }

    @Test
    @WithMockUser(username = "admin")
    void searchFiltersByClassTextAndDate() throws Exception {
        mvc.perform(get("/api/ui/v1/events")
                        .param("eventClassCode", "1")
                        .param("aPartyId", "830000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].normalisedEventId").value(1002))
                .andExpect(jsonPath("$.items[0].eventClass").value("Error"));

        mvc.perform(get("/api/ui/v1/events").param("fromEventDate", "2026-11-03T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    @WithMockUser(username = "admin")
    void searchFiltersNumericIdsByPartialText() throws Exception {
        // Regression: a bigint column compared with LIKE produced
        // "operator does not exist: bigint ~~ text" (HTTP 500) before the cast.
        mvc.perform(get("/api/ui/v1/events").param("normalisedEventId", "1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].normalisedEventId").value(1001));

        mvc.perform(get("/api/ui/v1/events").param("parentNormalisedEventId", "1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    @WithMockUser(username = "admin")
    void searchSortsByCharge() throws Exception {
        mvc.perform(get("/api/ui/v1/events").param("sort", "charge").param("direction", "desc")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].normalisedEventId").value(1003));
    }

    @Test
    @WithMockUser(username = "admin")
    void detailIsReadOnlyAndHistoryListsChildren() throws Exception {
        mvc.perform(get("/api/ui/v1/events/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readOnly").value(true))
                .andExpect(jsonPath("$.eventStartDate").value("2026-11-01T10:00:00"))
                .andExpect(jsonPath("$.attachmentPresent").value(false));

        mvc.perform(get("/api/ui/v1/events/1001/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(0));
    }

    @Test
    @WithMockUser(username = "admin")
    void eventDetailHasNoUpdateEndpoint() throws Exception {
        mvc.perform(put("/api/ui/v1/events/1001").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @WithMockUser(username = "admin")
    void unknownEventReturnsStandardError() throws Exception {
        mvc.perform(get("/api/ui/v1/events/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.correlationId").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @WithMockUser(username = "admin")
    void placeholderActionReturns501AndIsAudited() throws Exception {
        mvc.perform(post("/api/ui/v1/events/1002/actions")
                        .contentType(APPLICATION_JSON)
                        .content("{\"action\":\"ReOrder\"}"))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("PLACEHOLDER_NOT_IMPLEMENTED"));

        Long auditRows = jdbc.queryForObject(
                "select count(*) from audit.audit_entry where action = 'PLACEHOLDER_ACTION' and resource_id = '1002'",
                Long.class);
        assertThat(auditRows).isEqualTo(1L);
        String classCode = jdbc.queryForObject(
                "select event_class_code::text from event.normalised_event where normalised_event_id = 1002",
                String.class);
        assertThat(classCode).isEqualTo("1");
    }

    @Test
    @WithMockUser(username = "admin")
    void validationErrorsUseTheStandardShape() throws Exception {
        mvc.perform(get("/api/ui/v1/events").param("size", "999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mvc.perform(get("/api/ui/v1/events").param("fromEventDate", "2026-12-01T00:00:00")
                        .param("toEventDate", "2026-11-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin")
    void baseInfoCrudWorksAndDeleteIsGuarded() throws Exception {
        String typeBody = mvc.perform(post("/api/ui/v1/reference-types")
                        .contentType(APPLICATION_JSON)
                        .content("{\"typeLabel\":\"TEST_TYPE\",\"abbreviation\":\"TEST\",\"description\":\"test\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long typeId = extractId(typeBody, "typeId");

        mvc.perform(post("/api/ui/v1/reference-codes")
                        .contentType(APPLICATION_JSON)
                        .content("{\"referenceTypeId\":" + typeId
                                + ",\"fullName\":\"FULL\",\"shortName\":\"SHORT\",\"detail\":\"d\",\"enabled\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enabled").value(true));

        // The type still owns the code, so the guarded delete is refused.
        mvc.perform(delete("/api/ui/v1/reference-types/" + typeId)).andExpect(status().isConflict());

        mvc.perform(delete("/api/ui/v1/reference-codes/" + typeId + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // Soft delete keeps the row, so the type is still not deletable.
        mvc.perform(delete("/api/ui/v1/reference-types/" + typeId)).andExpect(status().isConflict());

        jdbc.update("delete from basedata.reference_code where reference_type_id = ?", typeId);
        mvc.perform(delete("/api/ui/v1/reference-types/" + typeId)).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin")
    void securityCrudCoversUsersProfilesMenusAndPasswordHashing() throws Exception {
        String userBody = mvc.perform(post("/api/ui/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"operatorId":9001,"userName":"POC Tester","loginName":"poc.tester",
                                 "profileId":5,"status":"ACTIVE","email":"tester@poc.invalid"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long userId = extractId(userBody, "userId");

        mvc.perform(put("/api/ui/v1/users/" + userId + "/password")
                        .contentType(APPLICATION_JSON)
                        .content("{\"password\":\"PocOnly#123\",\"confirmPassword\":\"PocOnly#123\"}"))
                .andExpect(status().isNoContent());

        // The test transaction has not committed yet, so flush the JPA changes
        // before reading the row with JdbcTemplate.
        entityManager.flush();
        String hash = jdbc.queryForObject("select password_hash from security.app_user where user_id = ?",
                String.class, userId);
        assertThat(hash).startsWith("$2").doesNotContain("PocOnly#123");

        mvc.perform(post("/api/ui/v1/profiles")
                        .contentType(APPLICATION_JSON)
                        .content("{\"profileName\":\"POC Profile\",\"description\":\"poc\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/ui/v1/menus")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"menuName":"POC Menu","url":"/poc","level":1,"order":9,
                                 "system":"RTC WOM","visible":true}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/ui/v1/menus/1")).andExpect(status().isConflict());
    }

    private static long extractId(String json, String field) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\"" + field + "\":(\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("missing " + field + " in " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    @Test
    @WithMockUser(username = "viewer.poc")
    void inactiveUserIsForbidden() throws Exception {
        mvc.perform(get("/api/ui/v1/events")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "billing.poc")
    void profileWithoutPermissionIsDenied() throws Exception {
        mvc.perform(get("/api/ui/v1/users")).andExpect(status().isForbidden());
    }
}
