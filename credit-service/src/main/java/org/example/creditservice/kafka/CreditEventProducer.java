package org.example.creditservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
public class CreditEventProducer {
    private static final Logger logger = LoggerFactory.getLogger(CreditEventProducer.class);
    private static final String TOPIC = "credit-decisions";

    private final KafkaTemplate<String, CreditDecisionEvent> kafkaTemplate;
    @Value("${app.kafka.enabled:false}")
    private boolean enabled;

    public CreditEventProducer(KafkaTemplate<String, CreditDecisionEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(CreditDecisionEvent event) {
        if (!enabled) return;
        try {
            kafkaTemplate.send(TOPIC, event.eventId(), event)
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            logger.error("Could not publish credit decision event {}", event.reference(), exception);
                        } else {
                            logger.debug("Published credit decision event {}", event.reference());
                        }
                    });
        } catch (RuntimeException exception) {
            logger.error("Could not publish credit decision event {}", event.reference(), exception);
        }
    }
}
