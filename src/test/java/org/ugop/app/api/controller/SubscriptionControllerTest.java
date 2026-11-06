package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.api.dto.PaymentResponse;
import org.ugop.app.api.dto.SubscriptionResponse;
import org.ugop.app.application.service.SubscriptionService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SubscriptionController.class)
@AutoConfigureMockMvc(addFilters = false)
class SubscriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SubscriptionService subscriptionService;

    @Test
    void createsSubscriptionAndListsByMember() throws Exception {
        SubscriptionResponse response = new SubscriptionResponse(5L, 1L, "2026", new BigDecimal("120.00"),
                "PENDING", Instant.parse("2025-01-01T00:00:00Z"));
        when(subscriptionService.createSubscription(org.mockito.ArgumentMatchers.any())).thenReturn(response);
        when(subscriptionService.getSubscriptionsByMember(1L)).thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\":1,\"season\":\"2026\",\"amount\":120.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
        mockMvc.perform(get("/api/v1/subscriptions/member/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].season").value("2026"));
    }

    @Test
    void createsAndListsPayments() throws Exception {
        PaymentResponse response = new PaymentResponse(7L, 5L, new BigDecimal("60.00"), "CASH",
                Instant.parse("2025-01-01T00:00:00Z"));
        when(subscriptionService.addPayment(org.mockito.ArgumentMatchers.any())).thenReturn(response);
        when(subscriptionService.getPaymentsBySubscription(5L)).thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/subscriptions/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subscriptionId\":5,\"amount\":60.00,\"paymentMethod\":\"CASH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(60));
        mockMvc.perform(get("/api/v1/subscriptions/5/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].paymentMethod").value("CASH"));
    }

    @Test
    void rejectsPaymentWithNonPositiveAmount() throws Exception {
        mockMvc.perform(post("/api/v1/subscriptions/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subscriptionId\":5,\"amount\":0,\"paymentMethod\":\"CASH\"}"))
                .andExpect(status().isBadRequest());
    }
}
