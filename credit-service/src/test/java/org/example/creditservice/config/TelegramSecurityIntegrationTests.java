package org.example.creditservice.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.example.creditservice.entity.TelegramLinkCode;
import org.example.creditservice.repository.TelegramLinkCodeRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.import=optional:configserver:http://localhost:8888",
        "spring.datasource.url=jdbc:h2:mem:telegram-security-test;DB_CLOSE_DELAY=-1",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "security.telegram-bot-key=test-key"
})
class TelegramSecurityIntegrationTests {
    @LocalServerPort
    private int port;

    @Autowired
    private TelegramLinkCodeRepository linkCodes;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void redeemEndpointUsesBotKeyInsteadOfRequiringKeycloakBearerToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/api/telegram/redeem"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"code\":\"test\",\"chatId\":\"test\"}"))
                .build();

        assertEquals(403, httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void redeemEndpointReturnsGoneForAnUnknownLinkCode() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/api/telegram/redeem"))
                .header("Content-Type", "application/json")
                .header("X-Telegram-Bot-Key", "test-key")
                .POST(HttpRequest.BodyPublishers.ofString("{\"code\":\"unknown\",\"chatId\":\"test\"}"))
                .build();

        assertEquals(410, httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void redeemEndpointAcceptsAValidLinkCode() throws Exception {
        linkCodes.save(new TelegramLinkCode("valid-code", "customer-1", Instant.now().plusSeconds(600)));
        HttpRequest request = HttpRequest.newBuilder(uri("/api/telegram/redeem"))
                .header("Content-Type", "application/json")
                .header("X-Telegram-Bot-Key", "test-key")
                .POST(HttpRequest.BodyPublishers.ofString("{\"code\":\"valid-code\",\"chatId\":\"test-chat\"}"))
                .build();

        assertEquals(204, httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void customerEndpointsStillRequireKeycloakBearerToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/api/credit-applications/mine"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        assertEquals(401, httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void telegramLinkCodeEndpointStillRequiresKeycloakBearerToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/api/telegram/link-codes"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        assertEquals(401, httpClient.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
