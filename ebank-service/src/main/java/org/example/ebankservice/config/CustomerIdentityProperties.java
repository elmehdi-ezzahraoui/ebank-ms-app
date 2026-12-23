package org.example.ebankservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "app.customer")
public class CustomerIdentityProperties {
    private Map<String, Long> identityMappings = new HashMap<>();

    public Map<String, Long> getIdentityMappings() {
        return identityMappings;
    }

    public void setIdentityMappings(Map<String, Long> identityMappings) {
        this.identityMappings = identityMappings;
    }
}
