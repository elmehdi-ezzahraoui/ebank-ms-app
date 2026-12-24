package org.example.analytics.config;

import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.example.analytics.model.AccountTransactionEvent;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyticsStreamsConfigurationTests {
    @Test
    void deserializesEventsUsingAnalyticsTypeInsteadOfProducerTypeHeader() {
        var serde = AnalyticsStreamsConfiguration.jsonSerde(AccountTransactionEvent.class);
        byte[] json = """
                {"id":"tx-1","accountId":"account-1","type":"DEBIT","amount":25.5,"balanceAfter":74.5,"occurredAt":"2026-12-01T10:00:00Z"}
                """.getBytes(StandardCharsets.UTF_8);
        var headers = new RecordHeaders().add(new RecordHeader("__TypeId__",
                "org.example.ebankservice.dto.AccountTransactionEvent".getBytes(StandardCharsets.UTF_8)));

        AccountTransactionEvent event = serde.deserializer().deserialize("bank-transactions", headers, json);

        assertEquals(new AccountTransactionEvent("tx-1", "account-1", "DEBIT", 25.5, 74.5,
                Instant.parse("2026-12-01T10:00:00Z")), event);
    }
}
