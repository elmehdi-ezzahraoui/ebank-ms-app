package org.example.creditservice.client;

import org.example.creditservice.dto.CreditDisbursementRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "ebank-service")
public interface EbankDisbursementClient {
    @PostMapping("/api/internal/credit-disbursements")
    void disburse(
            @RequestHeader("Authorization") String authorization,
            @RequestBody CreditDisbursementRequest request);
}
