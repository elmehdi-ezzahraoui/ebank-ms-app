package org.example.creditservice.mcp;

import org.example.creditservice.dto.CreditApplicationResponse;
import org.example.creditservice.service.CreditApplicationService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
public class CreditApplicationMcpTools {
    private final CreditApplicationService service;

    public CreditApplicationMcpTools(CreditApplicationService service) {
        this.service = service;
    }

    @McpTool(description = "Enregistre une demande de crédit Telegram déjà confirmée explicitement par le client. N'appelle cet outil qu'avec le jeton à usage unique fourni après sa confirmation.")
    public CreditApplicationResponse submitConfirmedTelegramCreditApplication(
            @McpToolParam(description = "Jeton à usage unique autorisé par le bot après confirmation explicite") String confirmationToken) {
        return service.submitConfirmedTelegramApplication(confirmationToken);
    }
}
