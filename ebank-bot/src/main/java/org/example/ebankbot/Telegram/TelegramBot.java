package org.example.ebankbot.Telegram; // Adaptez selon votre package

import org.example.ebankbot.agents.ebankIAAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class TelegramBot extends TelegramLongPollingBot {
    private static final Logger logger = LoggerFactory.getLogger(TelegramBot.class);

    @Value("${telegram.token:}")
    private String telegramBotToken;

    @Value("${telegram.bot.username:EbankBot}")
    private String telegramBotUsername;

    private final ebankIAAgent aiAgent;
    private final RestClient restClient;
    private final String creditServiceUrl;
    private final String creditBotKey;
    private final ConcurrentMap<String, PendingCredit> pendingCredits = new ConcurrentHashMap<>();
    private boolean registered;

    public TelegramBot(
            ebankIAAgent aiAgent,
            RestClient.Builder restClientBuilder,
            @Value("${banking-services.credit-url:http://localhost:8086}") String creditServiceUrl,
            @Value("${banking-services.credit-bot-key:}") String creditBotKey) {
        this.aiAgent = aiAgent;
        this.restClient = restClientBuilder.build();
        this.creditServiceUrl = creditServiceUrl;
        this.creditBotKey = creditBotKey;
        logger.info("Telegram credit-service URL: {}; bot key configured: {}",
                creditServiceUrl, !creditBotKey.isBlank());
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Scheduled(fixedDelay = 30000)
    public synchronized void registerTelegramBot() {
        if (registered || telegramBotToken == null || telegramBotToken.isBlank()) {
            return;
        }

        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
            registered = true;
        } catch (TelegramApiException e) {
            logger.error("Telegram registration failed; will retry in 30 seconds", e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        String chatId = update.getMessage().getChatId().toString();
        String userMessage = update.getMessage().getText().trim();
        PendingCredit current = pendingCredits.get(chatId);
        if (current != null && current.expiresAt().isBefore(Instant.now())) {
            pendingCredits.remove(chatId);
            send(chatId, "La conversation a expiré. Aucune demande n'a été créée. Envoyez /credit pour recommencer.");
            return;
        }
        pendingCredits.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(Instant.now()));

        try {
            if (!"private".equals(update.getMessage().getChat().getType())) {
                send(chatId, "Pour protéger votre compte, utilisez le bot dans une conversation privée.");
                return;
            }
            if (userMessage.startsWith("/link ")) {
                linkTelegramAccount(chatId, userMessage.substring(6).trim());
                return;
            }
            if (userMessage.equalsIgnoreCase("/credit")) {
                Boolean linked = restClient.get()
                        .uri(creditServiceUrl + "/api/telegram/linked/" + chatId)
                        .header("X-Telegram-Bot-Key", creditBotKey)
                        .retrieve()
                        .body(Boolean.class);
                if (!Boolean.TRUE.equals(linked)) {
                    send(chatId, "Associez d'abord votre compte depuis votre espace Angular avec un code "
                            + "d'association, puis envoyez /link CODE ici.");
                    return;
                }
                pendingCredits.put(chatId, new PendingCredit(null, null, Instant.now().plus(10, ChronoUnit.MINUTES)));
                send(chatId, "Quel montant souhaitez-vous emprunter ? (en euros)");
                return;
            }
            if (userMessage.equalsIgnoreCase("/annuler")) {
                pendingCredits.remove(chatId);
                send(chatId, "La demande en cours a été annulée. Aucune demande n'a été créée.");
                return;
            }

            PendingCredit pending = pendingCredits.get(chatId);
            if (pending != null) {
                if (pending.expiresAt().isBefore(Instant.now())) {
                    pendingCredits.remove(chatId);
                    send(chatId, "La conversation a expiré. Aucune demande n'a été créée. Envoyez /credit pour recommencer.");
                    return;
                }
                processCreditReply(chatId, userMessage, pending);
                return;
            }

            String aiResponse = aiAgent.chat(userMessage, chatId);
            send(chatId, aiResponse);
        } catch (RuntimeException exception) {
            logger.error("Telegram request failed for chat {}", chatId, exception);
            send(chatId, "Le traitement a échoué. Vérifiez votre espace E-Bank avant de réessayer.");
        }
    }

    private void linkTelegramAccount(String chatId, String code) {
        if (code.isBlank()) {
            send(chatId, "Usage : /link CODE (le code est fourni depuis votre espace E-Bank).");
            return;
        }
        try {
            restClient.post()
                    .uri(creditServiceUrl + "/api/telegram/redeem")
                    .header("X-Telegram-Bot-Key", creditBotKey)
                    .body(new LinkRequest(code, chatId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            logger.error("Telegram link request to {}/api/telegram/redeem returned HTTP {}: {}",
                    creditServiceUrl, exception.getStatusCode(), exception.getResponseBodyAsString());
            int status = exception.getStatusCode().value();
            if (status == 410) {
                send(chatId, "Ce code d'association est invalide ou expiré. Générez un nouveau code dans "
                        + "votre espace E-Bank et envoyez /link CODE avant son expiration.");
                return;
            }
            if (status == 404) {
                send(chatId, "Le service de liaison Telegram est introuvable. L'adresse du service de crédit "
                        + "est à vérifier ; réessayez plus tard.");
                return;
            }
            if (status == 409) {
                send(chatId, "Cette association existe déjà avec un autre compte. Pour éviter de rattacher "
                        + "une demande au mauvais client, vérifiez le compte E-Bank utilisé ou contactez un conseiller.");
                return;
            }
            throw exception;
        }
        send(chatId, "Votre compte Telegram est associé à votre identité E-Bank.");
    }

    private void processCreditReply(String chatId, String reply, PendingCredit pending) {
        if (pending.amount() == null) {
            try {
                BigDecimal amount = new BigDecimal(reply.replace(',', '.'));
                if (amount.compareTo(BigDecimal.ONE) < 0 || amount.compareTo(new BigDecimal("10000000")) > 0) {
                    send(chatId, "Le montant doit être compris entre 1 et 10 000 000 euros.");
                    return;
                }
                pendingCredits.put(chatId, new PendingCredit(amount, null, pending.expiresAt()));
                send(chatId, "Sur combien de mois souhaitez-vous étaler le crédit ?");
            } catch (NumberFormatException exception) {
                send(chatId, "Saisissez un montant valide, par exemple 15000.");
            }
            return;
        }
        if (pending.durationMonths() == null) {
            try {
                int duration = Integer.parseInt(reply);
                if (duration < 1 || duration > 360) {
                    send(chatId, "La durée doit être comprise entre 1 et 360 mois.");
                    return;
                }
                PendingCredit completed = new PendingCredit(pending.amount(), duration, pending.expiresAt());
                pendingCredits.put(chatId, completed);
                send(chatId, "Récapitulatif : " + completed.amount() + " EUR sur "
                        + duration + " mois. Répondez exactement CONFIRMER pour déposer la demande, "
                        + "ou /annuler pour abandonner.");
            } catch (NumberFormatException exception) {
                send(chatId, "Saisissez une durée en mois, par exemple 36.");
            }
            return;
        }
        if (!reply.equalsIgnoreCase("CONFIRMER")) {
            send(chatId, "La demande n'est pas encore déposée. Répondez exactement CONFIRMER ou /annuler.");
            return;
        }

        TelegramConfirmation confirmation = restClient.post()
                .uri(creditServiceUrl + "/api/telegram/confirmations")
                .header("X-Telegram-Bot-Key", creditBotKey)
                .body(new ConfirmationRequest(chatId, pending.amount(), pending.durationMonths()))
                .retrieve()
                .body(TelegramConfirmation.class);
        if (confirmation == null || confirmation.confirmationToken() == null) {
            throw new IllegalStateException("The credit service did not authorize the confirmed Telegram request");
        }
        pendingCredits.remove(chatId);

        RuntimeException mcpFailure = null;
        try {
            aiAgent.submitConfirmedTelegramCredit(confirmation.confirmationToken(), chatId);
        } catch (RuntimeException exception) {
            mcpFailure = exception;
            logger.error("MCP invocation failed for chat {}", chatId, exception);
        }

        CreditApplicationResult result;
        try {
            result = restClient.get()
                    .uri(creditServiceUrl + "/api/telegram/confirmations/"
                            + confirmation.confirmationToken() + "/application")
                    .header("X-Telegram-Bot-Key", creditBotKey)
                    .retrieve()
                    .body(CreditApplicationResult.class);
        } catch (RestClientResponseException exception) {
            if (mcpFailure != null) {
                throw new IllegalStateException("MCP could not confirm the credit application", mcpFailure);
            }
            throw exception;
        }
        if (result == null) {
            throw new IllegalStateException("The MCP tool did not return the saved credit application");
        }
        send(chatId, "Votre demande est enregistrée. Référence : " + result.reference()
                + ". Statut : " + result.status() + ".");
    }

    private void send(String chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(text);
        try {
            execute(message);
        } catch (TelegramApiException exception) {
            logger.error("Could not send Telegram reply to chat {}", chatId, exception);
        }
    }

    public void notifyCreditDecision(String chatId, boolean accepted, String reference, String reason) {
        String decision = accepted ? "acceptée" : "refusée";
        send(chatId, "La demande de crédit " + reference + " a été " + decision
                + ". Motif : " + reason);
    }

    private record PendingCredit(BigDecimal amount, Integer durationMonths, Instant expiresAt) {}
    private record LinkRequest(String code, String chatId) {}
    private record ConfirmationRequest(String chatId, BigDecimal amount, int durationMonths) {}
    private record TelegramConfirmation(String confirmationToken, String expiresAt) {}
    private record CreditApplicationResult(String reference, String status) {}
}