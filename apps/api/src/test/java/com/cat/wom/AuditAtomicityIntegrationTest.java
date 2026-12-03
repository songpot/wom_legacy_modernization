package com.cat.wom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.cat.wom.credit.domain.AuditTrail;
import com.cat.wom.support.ApiClient;
import com.cat.wom.support.ApiClient.ApiResponse;
import com.cat.wom.support.PostgresTestSupport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuditAtomicityIntegrationTest extends PostgresTestSupport {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    AuditTrail auditTrail;

    ApiClient api;
    String token;

    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE TABLE credit_audit, credit_record, poc_session, poc_user RESTART IDENTITY CASCADE");
        jdbc.update("""
                insert into poc_user (username, display_name, role, password_hash, enabled, created_at)
                values ('operator', 'POC Operator', 'OPERATOR', ?, 1, current_timestamp)
                """, ENCODER.encode("Operator#2026"));
        api = new ApiClient("http://127.0.0.1:" + port);
        token = api.login("operator", "Operator#2026");
    }

    @Test
    void creditCreationRollsBackWhenAuditAppendFails() {
        doThrow(new IllegalStateException("audit sink unavailable")).when(auditTrail).append(any());

        ApiResponse response = api.post("/api/v1/credit-records",
                Map.of("primaryIdentity", "66000000123", "customerName", "Rollback Customer"), token);

        assertThat(response.status()).isEqualTo(500);
        assertThat(response.body().path("code").asString()).isEqualTo("internal_error");
        Long credits = jdbc.queryForObject("select count(*) from credit_record", Long.class);
        assertThat(credits).isZero();
    }
}
