package com.gymtracker;

import com.gymtracker.ai.AiClientProperties;
import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.ai.AiServiceException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AiServiceClientTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private AiServiceClient buildClient(int port, int maxRetries) {
        AiClientProperties props = new AiClientProperties();
        props.setNlpUrl("http://localhost:" + port);
        props.setExerciseUrl("http://localhost:" + port);
        props.setNutritionUrl("http://localhost:" + port);
        props.setLifestyleUrl("http://localhost:" + port);
        props.setMaxRetries(maxRetries);
        props.setRetryBackoffMs(10);

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(1000);
        return new AiServiceClient(RestClient.builder().requestFactory(factory).build(), props);
    }

    @Test
    void retriesOnTransient503AndSucceeds() throws Exception {
        AtomicInteger calls = new AtomicInteger(0);
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/nlp/parse", exchange -> {
            int attempt = calls.incrementAndGet();
            byte[] payload;
            int code;
            if (attempt == 1) {
                code = 503;
                payload = "{\"detail\":\"temporarily busy\"}".getBytes(StandardCharsets.UTF_8);
            } else {
                code = 200;
                payload = "{\"intent\":\"workout_generation\",\"recommender_request\":\"chest dumbbell\"}".getBytes(StandardCharsets.UTF_8);
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        server.start();

        AiServiceClient client = buildClient(server.getAddress().getPort(), 2);
        AiDtos.ParsedRequestDto parsed = client.parseNlp("chest dumbbell");

        assertEquals(2, calls.get());
        assertEquals("workout_generation", parsed.getIntent());
        assertEquals("chest dumbbell", parsed.getRecommenderRequest());
    }

    @Test
    void doesNotRetryOn422ClientError() throws Exception {
        AtomicInteger calls = new AtomicInteger(0);
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/nlp/parse", exchange -> {
            calls.incrementAndGet();
            byte[] payload = "{\"detail\":\"invalid input\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(422, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        server.start();

        AiServiceClient client = buildClient(server.getAddress().getPort(), 2);
        AiServiceException ex = assertThrows(AiServiceException.class, () -> client.parseNlp("bad"));

        assertEquals(1, calls.get());
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatus());
    }
}
