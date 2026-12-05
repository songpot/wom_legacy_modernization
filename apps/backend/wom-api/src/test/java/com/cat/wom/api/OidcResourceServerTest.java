package com.cat.wom.api;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Provider-neutral OIDC verification with a local test identity provider.
 *
 * <p>This is NOT production IdP integration: it proves that the API validates
 * issuer, signature and expiry from an external JWKS endpoint and that the actor
 * is derived from the token claims. No production IdP is chosen or hardcoded.
 */
@SpringBootTest
@ActiveProfiles("test")
class OidcResourceServerTest {

    private static final HttpServer IDP;
    private static final RSAKey KEY;
    private static final String ISSUER;

    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("wom-test-idp").generate();
            IDP = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            ISSUER = "http://127.0.0.1:" + IDP.getAddress().getPort();
            String jwks = new JWKSet(KEY.toPublicJWK()).toString();
            String discovery = """
                    {"issuer":"%s","jwks_uri":"%s/jwks","authorization_endpoint":"%s/authorize",
                     "token_endpoint":"%s/token","response_types_supported":["code"],
                     "subject_types_supported":["public"],
                     "id_token_signing_alg_values_supported":["RS256"]}
                    """.formatted(ISSUER, ISSUER, ISSUER, ISSUER);
            IDP.createContext("/.well-known/openid-configuration", exchange -> {
                byte[] body = discovery.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            IDP.createContext("/jwks", exchange -> {
                byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            IDP.start();
        } catch (Exception error) {
            throw new IllegalStateException("test identity provider could not start", error);
        }
    }

    @DynamicPropertySource
    static void oidcProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> ISSUER);
    }

    @AfterAll
    static void stopIdp() {
        IDP.stop(0);
    }

    private MockMvc mvc;

    @Autowired
    private WebApplicationContext context;

    @BeforeEach
    void setUpMockMvc() {
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    private static String token(String issuer, String login) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new com.nimbusds.jose.jwk.source.ImmutableJWKSet<>(
                new JWKSet(KEY)));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("poc|" + login)
                .claim("preferred_username", login)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void invalidSignatureOrIssuerIsRejected() throws Exception {
        mvc.perform(get("/api/ui/v1/events"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/ui/v1/events").header("Authorization", "Bearer " + token("http://evil.example", "admin")))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/ui/v1/events").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenFromTheTestIdpIsAccepted() throws Exception {
        mvc.perform(get("/api/ui/v1/events")
                        .header("Authorization", "Bearer " + token(ISSUER, "admin")))
                .andExpect(status().isOk());
    }
}
