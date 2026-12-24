package org.example.ebankservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EbankServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void accountApiIsForbiddenToClientsAndAvailableToAdvisors() throws Exception {
        mockMvc.perform(get("/api/accounts").with(jwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/accounts").with(jwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"))))
                .andExpect(status().isOk());
    }

    @Test
    void clientCanReachTransactionEndpointWhichStillChecksAccountOwnership() throws Exception {
        mockMvc.perform(post("/api/accounts/nonexistent-account/transactions")
                        .with(jwt()
                                .jwt(token -> token.claim("customerId", 1))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType("application/json")
                        .content("""
                                {"type":"DEBIT","amount":1}
                                """))
                .andExpect(status().isNotFound());
    }

}
