package com.cat.wom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cat.wom.support.ApiClient;
import com.cat.wom.support.ApiClient.ApiResponse;
import com.cat.wom.support.PostgresTestSupport;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreditApiIntegrationTest extends PostgresTestSupport {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    ApiClient api;
    String operatorToken;
    String viewerToken;

    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE TABLE credit_audit, credit_record, poc_session, poc_user RESTART IDENTITY CASCADE");
        seedUser("operator", "POC Operator", "OPERATOR", "Operator#2026");
        seedUser("viewer", "POC Viewer", "VIEWER", "Viewer#2026");
        api = new ApiClient("http://127.0.0.1:" + port);
        operatorToken = api.login("operator", "Operator#2026");
        viewerToken = api.login("viewer", "Viewer#2026");
    }

    @Test
    void unauthenticatedAndInvalidSessionsAreRejected() {
        ApiResponse anonymous = api.get("/api/v1/credit-records", null);
        assertThat(anonymous.status()).isEqualTo(401);
        assertThat(anonymous.body().path("code").asString()).isEqualTo("unauthorized");
        assertThat(anonymous.body().path("correlationId").asString()).isNotBlank();

        assertThat(api.get("/api/v1/credit-records", "not-a-session").status()).isEqualTo(401);
    }

    @Test
    void viewerCanReadButCannotWrite() {
        assertThat(api.get("/api/v1/credit-records", viewerToken).status()).isEqualTo(200);

        ApiResponse create = api.post("/api/v1/credit-records", fullBody("66000000001"), viewerToken);
        assertThat(create.status()).isEqualTo(403);
        assertThat(create.body().path("code").asString()).isEqualTo("forbidden");
    }

    @Test
    void operatorCrudProducesAuditBeforeAndAfter() {
        ApiResponse created = api.post("/api/v1/credit-records", fullBody("66000000001"), operatorToken,
                "corr-create-1");
        assertThat(created.status()).isEqualTo(201);
        long id = created.body().path("id").asLong();
        assertThat(created.body().path("status").asString()).isEqualTo("ACTIVE");
        assertThat(created.body().path("dataOrigin").asString()).isEqualTo("USER");
        assertThat(created.body().path("version").asInt()).isZero();

        ApiResponse list = api.get("/api/v1/credit-records?identity=66000000001", operatorToken);
        assertThat(list.body().path("totalElements").asLong()).isEqualTo(1);

        ApiResponse createAudit = api.get("/api/v1/credit-records/" + id + "/audit", operatorToken);
        assertThat(createAudit.body()).hasSize(1);
        assertThat(createAudit.body().get(0).path("action").asString()).isEqualTo("CREATE");
        assertThat(createAudit.body().get(0).path("actorId").asString()).isEqualTo("operator");
        assertThat(createAudit.body().get(0).path("correlationId").asString()).isEqualTo("corr-create-1");
        assertThat(createAudit.body().get(0).path("afterValues").path("creditLimitType").asString())
                .isEqualTo("AUTO");
        assertThat(isAbsent(createAudit.body().get(0).path("beforeValues"))).isTrue();

        Map<String, Object> update = fullBody("66000000001");
        update.put("version", 0);
        update.put("autoLimit", "2500.00");
        ApiResponse updated = api.put("/api/v1/credit-records/" + id, update, operatorToken);
        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.body().path("version").asInt()).isEqualTo(1);
        assertThat(updated.body().path("autoLimit").decimalValue()).isEqualByComparingTo("2500.00");

        ApiResponse updateAudit = api.get("/api/v1/credit-records/" + id + "/audit", operatorToken);
        assertThat(updateAudit.body()).hasSize(2);
        assertThat(updateAudit.body().get(1).path("action").asString()).isEqualTo("UPDATE");
        assertThat(updateAudit.body().get(1).path("beforeValues").path("autoLimit").decimalValue())
                .isEqualByComparingTo("1500.00");
        assertThat(updateAudit.body().get(1).path("afterValues").path("autoLimit").decimalValue())
                .isEqualByComparingTo("2500.00");

        ApiResponse stale = api.put("/api/v1/credit-records/" + id, update, operatorToken);
        assertThat(stale.status()).isEqualTo(409);
        assertThat(stale.body().path("code").asString()).isEqualTo("conflict");

        ApiResponse deactivated = api.post("/api/v1/credit-records/" + id + "/deactivate", null, operatorToken);
        assertThat(deactivated.status()).isEqualTo(200);
        assertThat(deactivated.body().path("status").asString()).isEqualTo("INACTIVE");

        ApiResponse secondDeactivate = api.post("/api/v1/credit-records/" + id + "/deactivate", null,
                operatorToken);
        assertThat(secondDeactivate.status()).isEqualTo(409);

        ApiResponse finalAudit = api.get("/api/v1/credit-records/" + id + "/audit", operatorToken);
        assertThat(finalAudit.body()).hasSize(3);
        assertThat(finalAudit.body().get(2).path("action").asString()).isEqualTo("DEACTIVATE");
        assertThat(finalAudit.body().get(2).path("beforeValues").path("status").asString()).isEqualTo("ACTIVE");
        assertThat(finalAudit.body().get(2).path("afterValues").path("status").asString()).isEqualTo("INACTIVE");
    }

    @Test
    void unconfirmedValuesArePreservedVerbatim() {
        Map<String, Object> body = new HashMap<>();
        body.put("primaryIdentity", "66000000099");
        body.put("creditLimitType", "UNMAPPED_CODE_9");
        body.put("autoLimit", "-1.25");
        body.put("effectiveStart", "2026-12-31");
        body.put("effectiveEnd", "2020-01-01");

        ApiResponse created = api.post("/api/v1/credit-records", body, operatorToken);
        assertThat(created.status()).isEqualTo(201);

        ApiResponse fetched = api.get("/api/v1/credit-records/" + created.body().path("id").asLong(), operatorToken);
        assertThat(fetched.body().path("creditLimitType").asString()).isEqualTo("UNMAPPED_CODE_9");
        assertThat(fetched.body().path("autoLimit").decimalValue()).isEqualByComparingTo("-1.25");
        assertThat(fetched.body().path("effectiveStart").asString()).isEqualTo("2026-12-31");
        assertThat(fetched.body().path("effectiveEnd").asString()).isEqualTo("2020-01-01");
        assertThat(isAbsent(fetched.body().path("customerName"))).isTrue();
    }

    @Test
    void technicalValidationRejectsOverlongIdentity() {
        Map<String, Object> body = fullBody("X".repeat(51));
        ApiResponse response = api.post("/api/v1/credit-records", body, operatorToken);
        assertThat(response.status()).isEqualTo(400);
        assertThat(response.body().path("code").asString()).isEqualTo("validation_failed");
    }

    @Test
    void searchSupportsPaginationSortingAndStatusFilter() {
        api.post("/api/v1/credit-records", bodyWithName("66000000003", "Charlie"), operatorToken);
        api.post("/api/v1/credit-records", bodyWithName("66000000001", "Alpha"), operatorToken);
        ApiResponse third = api.post("/api/v1/credit-records", bodyWithName("66000000002", "Bravo"),
                operatorToken);
        api.post("/api/v1/credit-records/" + third.body().path("id").asLong() + "/deactivate", null, operatorToken);

        ApiResponse page = api.get(
                "/api/v1/credit-records?page=0&size=2&sort=customerName&direction=asc", operatorToken);
        assertThat(page.body().path("totalElements").asLong()).isEqualTo(3);
        assertThat(page.body().path("totalPages").asInt()).isEqualTo(2);
        assertThat(page.body().path("items")).hasSize(2);
        assertThat(page.body().path("items").get(0).path("customerName").asString()).isEqualTo("Alpha");
        assertThat(page.body().path("items").get(1).path("customerName").asString()).isEqualTo("Bravo");

        ApiResponse inactive = api.get("/api/v1/credit-records?status=INACTIVE", operatorToken);
        assertThat(inactive.body().path("totalElements").asLong()).isEqualTo(1);

        ApiResponse nameFilter = api.get("/api/v1/credit-records?customerName=alp", operatorToken);
        assertThat(nameFilter.body().path("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void auditHistoryIsAppendOnly() {
        ApiResponse created = api.post("/api/v1/credit-records", fullBody("66000000001"), operatorToken);
        long id = created.body().path("id").asLong();

        assertThat(api.put("/api/v1/credit-records/" + id + "/audit", Map.of(), operatorToken).status())
                .isEqualTo(405);
        assertThat(api.delete("/api/v1/credit-records/" + id + "/audit", operatorToken).status())
                .isEqualTo(405);

        assertThatThrownBy(() -> jdbc.update("update credit_audit set actor_name = 'tampered'"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("delete from credit_audit"))
                .isInstanceOf(DataAccessException.class);
    }

    private static boolean isAbsent(tools.jackson.databind.JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    private void seedUser(String username, String displayName, String role, String rawPassword) {
        jdbc.update("""
                insert into poc_user (username, display_name, role, password_hash, enabled, created_at)
                values (?, ?, ?, ?, 1, current_timestamp)
                """, username, displayName, role, ENCODER.encode(rawPassword));
    }

    private static Map<String, Object> fullBody(String identity) {
        Map<String, Object> body = bodyWithName(identity, "Sample Customer");
        body.put("creditLimitType", "AUTO");
        body.put("autoLimit", "1500.00");
        body.put("effectiveStart", "2026-01-01");
        return body;
    }

    private static Map<String, Object> bodyWithName(String identity, String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("primaryIdentity", identity);
        body.put("customerName", name);
        return body;
    }
}
