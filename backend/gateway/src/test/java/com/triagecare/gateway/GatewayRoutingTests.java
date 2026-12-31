package com.triagecare.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Vérifie le routage de la gateway vers des services simulés :
 * /api/protocols/** vers ai-service, le reste de /api/** vers triage-service,
 * et aucune exposition des routes internes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTests {

    private static final HttpServer TRIAGE_STUB = startStub("triage-service");
    private static final HttpServer AI_STUB = startStub("ai-service");

    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void downstreamServices(DynamicPropertyRegistry registry) {
        registry.add("TRIAGE_SERVICE_URL", () -> baseUrl(TRIAGE_STUB));
        registry.add("AI_SERVICE_URL", () -> baseUrl(AI_STUB));
    }

    @AfterAll
    static void stopStubs() {
        TRIAGE_STUB.stop(0);
        AI_STUB.stop(0);
    }

    @Test
    void routesApiCallsToTriageService() throws Exception {
        HttpResponse<String> response = getAuthenticated("/api/patients");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("triage-service:/api/patients");
    }

    @Test
    void routesProtocolCallsToAiService() throws Exception {
        HttpResponse<String> response = getAuthenticated("/api/protocols/42");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("ai-service:/api/protocols/42");
    }

    @Test
    void doesNotExposeInternalRoutes() throws Exception {
        HttpResponse<String> response = get("/internal/suggestions");

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void exposesHealthEndpoint() throws Exception {
        HttpResponse<String> response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"");
    }

    @Test
    void rejectsApiCallsWithoutAToken() throws Exception {
        HttpResponse<String> response = get("/api/patients");

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void returnsADemoJwtAndRejectsWrongCredentials() throws Exception {
        HttpRequest login = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"doctor\",\"password\":\"demo\"}", StandardCharsets.UTF_8))
                .header("Content-Type", "application/json")
                .build();
        HttpResponse<String> loginResponse = http.send(login, HttpResponse.BodyHandlers.ofString());
        assertThat(loginResponse.statusCode()).isEqualTo(200);
        assertThat(loginResponse.body()).contains("\"role\":\"DOCTOR\"");
        assertThat(loginResponse.body()).contains("\"token\":\"");

        HttpRequest wrong = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"doctor\",\"password\":\"wrong\"}", StandardCharsets.UTF_8))
                .header("Content-Type", "application/json")
                .build();
        HttpResponse<String> wrongResponse = http.send(wrong, HttpResponse.BodyHandlers.ofString());
        assertThat(wrongResponse.statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getAuthenticated(String path) throws Exception {
        HttpRequest login = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"doctor\",\"password\":\"demo\"}", StandardCharsets.UTF_8))
                .header("Content-Type", "application/json")
                .build();
        HttpResponse<String> loginResponse = http.send(login, HttpResponse.BodyHandlers.ofString());
        String token = loginResponse.body().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Service HTTP minimal qui renvoie « nom-du-service:chemin-reçu ». */
    private static HttpServer startStub(String serviceName) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                byte[] body = (serviceName + ":" + exchange.getRequestURI().getPath())
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String baseUrl(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
