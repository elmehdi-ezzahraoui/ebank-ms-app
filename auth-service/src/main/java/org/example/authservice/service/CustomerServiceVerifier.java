package org.example.authservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
public class CustomerServiceVerifier implements EbankCustomerVerifier {
    private final RestClient restClient;
    private final String customerServiceUrl;

    public CustomerServiceVerifier(@Value("${banking-services.customer-service-url}") String customerServiceUrl) {
        this.restClient = RestClient.builder().build();
        this.customerServiceUrl = customerServiceUrl;
    }

    @Override
    public void verifyCustomerExists(String customerId) {
        try {
            Map<?, ?> customer = restClient.get()
                    .uri(customerServiceUrl + "/api/customers/{id}", customerId)
                    .retrieve()
                    .body(Map.class);
            if (customer == null || !customer.containsKey("id")) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Customer service returned an empty identity");
            }
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "E-Bank customer does not exist");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not verify the E-Bank customer", exception);
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Customer service is unavailable", exception);
        }
    }
}
