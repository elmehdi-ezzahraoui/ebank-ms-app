package org.example.creditservice.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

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
