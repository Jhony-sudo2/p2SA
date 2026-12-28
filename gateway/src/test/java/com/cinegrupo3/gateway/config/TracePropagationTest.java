package com.cinegrupo3.gateway.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/** El servicio simulado guarda el encabezado de la traza que recibe. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "eureka.client.enabled=false",
            "spring.test.observability.auto-configure=true",
            "security.jwt.secret-key=" + GatewayRoutesTest.SECRET
        })
class TracePropagationTest {
    private static final BlockingQueue<String> RECEIVED_TRACES = new LinkedBlockingQueue<>();

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void registerService(DynamicPropertyRegistry registry) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String trace = exchange.getRequestHeaders().getFirst("traceparent");
            RECEIVED_TRACES.add(trace == null ? "" : trace);
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        registry.add("spring.cloud.discovery.client.simple.instances.votacion[0].uri",
                () -> "http://localhost:" + server.getAddress().getPort());
    }

    @Test
    void sendsToTheServiceTheSameTraceIdItLogs(CapturedOutput output) throws InterruptedException {
        client.get().uri("/api/v1/elections/1/participation").exchange().expectStatus().isOk();

        String traceparent = RECEIVED_TRACES.poll(5, TimeUnit.SECONDS);
        assertNotNull(traceparent);
        String[] parts = traceparent.split("-");
        assertEquals(4, parts.length, "Encabezado traceparent: " + traceparent);
        String expectedField = "\"traceId\":\"" + parts[1] + "\"";
        // La línea se escribe al terminar la petición, un instante después de la respuesta.
        for (int attempt = 0; attempt < 50 && !output.getOut().contains(expectedField); attempt++) {
            Thread.sleep(100);
        }
        assertTrue(output.getOut().contains(expectedField));
    }
}
