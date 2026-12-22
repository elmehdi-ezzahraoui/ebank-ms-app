package org.example.ebankbot.kafka;

import org.example.ebankbot.Telegram.TelegramBot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class CreditEventConsumer {
    private static final Logger logger = LoggerFactory.getLogger(CreditEventConsumer.class);

    private final TelegramBot telegramBot;
    private final RestClient restClient;
    private final String creditServiceUrl;
    private final String creditBotKey;

    public CreditEventConsumer(
            TelegramBot telegramBot,
            RestClient.Builder restClientBuilder,
            @Value("${banking-services.credit-url:http://localhost:8086}") String creditServiceUrl,
            @Value("${banking-services.credit-bot-key:}") String creditBotKey) {
        this.telegramBot = telegramBot;
        this.restClient = restClientBuilder.build();
        this.creditServiceUrl = creditServiceUrl;
        this.creditBotKey = creditBotKey;
    }

    @KafkaListener(topics = "credit-decisions", groupId = "ebank-bot-group")
    public void consume(CreditDecisionEvent event) {
        logger.info("Received credit decision event: {}", event);
        try {
            String chatId = restClient.get()
                    .uri(creditServiceUrl + "/api/telegram/chat/{customerId}", event.customerId())
                    .header("X-Telegram-Bot-Key", creditBotKey)
                    .retrieve()
                    .body(String.class);
            if (chatId != null && !chatId.isBlank()) {
                telegramBot.notifyCreditDecision(chatId, event.accepted(), event.reference(), event.reason());
            }
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                logger.info("No Telegram chat linked to customer {}; skipping notification", event.customerId());
                return;
            }
            logger.error("Could not resolve Telegram chat for credit decision {}", event.reference(), exception);
            throw exception;
        }
    }
}
