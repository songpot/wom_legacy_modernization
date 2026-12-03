package com.cat.wom.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Minimal JSON-over-HTTP client used by API integration tests. */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final JsonMapper mapper = JsonMapper.builder().build();

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String login(String username, String password) {
        ApiResponse response = post("/api/v1/auth/login",
                Map.of("username", username, "password", password), null, null);
        if (response.status() != 200) {
            throw new IllegalStateException("Login failed: " + response.status() + " " + response.rawBody());
        }
        return response.body().path("token").asString();
    }

    public ApiResponse get(String path, String token) {
        return send("GET", path, null, token, null);
    }

    public ApiResponse post(String path, Object body, String token) {
        return send("POST", path, body, token, null);
    }

    public ApiResponse post(String path, Object body, String token, String correlationId) {
        return send("POST", path, body, token, correlationId);
    }

    public ApiResponse put(String path, Object body, String token) {
        return send("PUT", path, body, token, null);
    }

    public ApiResponse delete(String path, String token) {
        return send("DELETE", path, null, token, null);
    }

    private ApiResponse send(String method, String path, Object body, String token, String correlationId) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/json");
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            if (correlationId != null) {
                builder.header("X-Correlation-Id", correlationId);
            }
            if (body != null) {
                builder.header("Content-Type", "application/json");
                builder.method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            } else {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            }

            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = response.body() == null || response.body().isBlank()
                    ? null : mapper.readTree(response.body());
            return new ApiResponse(response.statusCode(), node, response.body());
        } catch (Exception ex) {
            throw new IllegalStateException("HTTP call failed: " + method + " " + path, ex);
        }
    }

    public record ApiResponse(int status, JsonNode body, String rawBody) {
    }
}
