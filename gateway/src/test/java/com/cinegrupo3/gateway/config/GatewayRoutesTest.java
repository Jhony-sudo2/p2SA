package com.cinegrupo3.gateway.config;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Cada servicio simulado responde con su nombre, el método y la ruta que recibió. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "eureka.client.enabled=false",
            "security.jwt.secret-key=" + GatewayRoutesTest.SECRET
        })
class GatewayRoutesTest {
    static final String SECRET = "dGVzdC1rZXktbXVzdC1iZS1tb3JlLXRoYW4tMzItYnl0ZXM=";

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void registerServices(DynamicPropertyRegistry registry) throws IOException {
        for (String service : List.of("elecciones", "empadronamiento", "votacion", "notificacion")) {
            int port = startService(service);
            registry.add("spring.cloud.discovery.client.simple.instances." + service + "[0].uri",
                    () -> "http://localhost:" + port);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "GET,    /api/v1/users/profile,                       elecciones,      /api/v1/users/profile",
        "POST,   /api/v1/elections,                           elecciones,      /api/v1/elections",
        "PATCH,  /api/v1/elections/E1/state,                  elecciones,      /api/v1/elections/E1/state",
        "PUT,    /api/v1/elections/E1/calendar,               elecciones,      /api/v1/elections/E1/calendar",
        "GET,    /api/v1/elections/E1/polling-stations,       elecciones,      /api/v1/elections/E1/polling-stations",
        "POST,   /api/v1/elections/E1/parties/2/candidacies,  elecciones,      /api/v1/elections/E1/parties/2/candidacies",
        "GET,    /api/v1/parties/mine,                        elecciones,      /api/v1/parties/mine",
        "POST,   /api/v1/candidacies/3/review,                elecciones,      /api/v1/candidacies/3/review",
        "GET,    /api/v1/polling-stations/4/tables,           elecciones,      /api/v1/polling-stations/4/tables",
        "DELETE, /api/v1/electoral-tables/5,                  elecciones,      /api/v1/electoral-tables/5",
        "GET,    /api/v1/files,                               elecciones,      /api/v1/files",
        "POST,   /api/v1/elections/1/register,                empadronamiento, /v1/elections/1/register",
        "GET,    /api/v1/elections/1/registration,            empadronamiento, /v1/elections/1/registration",
        "GET,    /api/v1/elections/1/registration-requests,   empadronamiento, /v1/elections/1/registration-requests",
        "GET,    /api/v1/elections/1/electoral-roll,          empadronamiento, /v1/elections/1/electoral-roll",
        "GET,    /api/v1/registration-sagas,                  empadronamiento, /v1/registration-sagas",
        "GET,    /api/v1/registration-sagas/abc,              empadronamiento, /v1/registration-sagas/abc",
        "POST,   /api/v1/demo/registration-fault,             empadronamiento, /v1/demo/registration-fault",
        "GET,    /api/v1/elections/1/ballot,                  votacion,        /v1/elections/1/ballot",
        "POST,   /api/v1/elections/1/votes,                   votacion,        /v1/elections/1/votes",
        "POST,   /api/v1/elections/1/results/preliminary/publication, votacion, /v1/elections/1/results/preliminary/publication",
        "POST,   /api/v1/elections/1/results/final/publication,       votacion, /v1/elections/1/results/final/publication",
        "GET,    /api/v1/notifications,                       notificacion,    /v1/notifications"
    })
    void sendsEachPrivateRouteToItsServiceOnlyWithToken(
            String method, String path, String service, String receivedPath) {
        client.method(HttpMethod.valueOf(method)).uri(path)
                .exchange()
                .expectStatus().isUnauthorized();

        client.method(HttpMethod.valueOf(method)).uri(path)
                .header("Authorization", "Bearer " + token())
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo(service + " " + method + " " + receivedPath);
    }

    @ParameterizedTest
    @CsvSource({
        "POST, /api/v1/login,                           elecciones,      /api/v1/login",
        "POST, /api/v1/users,                           elecciones,      /api/v1/users",
        "GET,  /api/files,                              elecciones,      /api/files",
        "GET,  /api/v1/elections/E1/catalog,            elecciones,      /api/v1/elections/E1/catalog",
        "GET,  /api/v1/elections/1/participation,       votacion,        /v1/elections/1/participation",
        "GET,  /api/v1/elections/1/results/preliminary, votacion,        /v1/elections/1/results/preliminary",
        "GET,  /api/v1/elections/1/results/final,       votacion,        /v1/elections/1/results/final",
        "GET,  /api/elecciones/v3/api-docs,             elecciones,      /api/v3/api-docs",
        "GET,  /api/empadronamiento/v3/api-docs,        empadronamiento, /v3/api-docs",
        "GET,  /api/votacion/v3/api-docs,               votacion,        /v3/api-docs",
        "GET,  /api/notificacion/v3/api-docs,           notificacion,    /v3/api-docs"
    })
    void sendsPublicRoutesWithoutToken(
            String method, String path, String service, String receivedPath) {
        client.method(HttpMethod.valueOf(method)).uri(path)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo(service + " " + method + " " + receivedPath);
    }

    @Test
    void doesNotExposeInternalEndpoints() {
        for (String path : List.of("/api/internal/v1/users/1", "/internal/v1/elections/1/registered-voters")) {
            client.get().uri(path)
                    .header("Authorization", "Bearer " + token())
                    .exchange()
                    .expectStatus().isNotFound();
        }
    }

    private static int startService(String service) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String received = service + " " + exchange.getRequestMethod() + " "
                    + exchange.getRequestURI().getPath();
            byte[] body = received.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        return server.getAddress().getPort();
    }

    private static String token() {
        return Jwts.builder()
                .setSubject("ciudadano")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .compact();
    }
}
