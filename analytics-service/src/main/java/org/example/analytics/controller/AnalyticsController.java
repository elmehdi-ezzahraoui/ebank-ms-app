package org.example.analytics.controller;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.example.analytics.config.AnalyticsStreamsConfiguration;
import org.example.analytics.model.TransactionTotals;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class AnalyticsController {
    private final StreamsBuilderFactoryBean streamsFactory;

    public AnalyticsController(StreamsBuilderFactoryBean streamsFactory) {
        this.streamsFactory = streamsFactory;
    }

    @GetMapping
    public List<MonthlyAnalytics> summaries(@RequestParam YearMonth period) {
        KafkaStreams streams = streamsFactory.getKafkaStreams();
        if (streams == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams is starting");
        }
        try {
            ReadOnlyKeyValueStore<String, TransactionTotals> store = streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsStreamsConfiguration.STORE_NAME,
                            QueryableStoreTypes.keyValueStore()));
            List<MonthlyAnalytics> results = new ArrayList<>();
            try (var entries = store.all()) {
                entries.forEachRemaining(entry -> {
                    String suffix = "|" + period;
                    if (entry.key.endsWith(suffix)) {
                        results.add(new MonthlyAnalytics(
                                entry.key.substring(0, entry.key.length() - suffix.length()),
                                period, entry.value.operationCount(), entry.value.debitCount(),
                                entry.value.creditCount(), entry.value.totalDebits(), entry.value.totalCredits()));
                    }
                });
            }
            return results;
        } catch (InvalidStateStoreException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Kafka Streams statistics are not ready yet", exception);
        }
    }

    public record MonthlyAnalytics(String accountId, YearMonth period, long operationCount,
                                   long debitCount, long creditCount, double totalDebits, double totalCredits) {}
}
