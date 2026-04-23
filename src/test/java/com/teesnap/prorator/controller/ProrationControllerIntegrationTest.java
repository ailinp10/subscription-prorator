package com.teesnap.prorator.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.teesnap.prorator.dto.ProrationRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests verifying full HTTP round-trips through the /api/prorate endpoint.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProrationControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static final String PRORATE_URL = "/api/prorate";

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    private static ProrationRequest req(String oldPrice, String newPrice, int total, int day) {
        return new ProrationRequest(new BigDecimal(oldPrice), new BigDecimal(newPrice), total, day);
    }

    // ── Happy Path ──────────────────────────────────────────────────

    @Nested
    @DisplayName("Successful Calculations")
    class SuccessTests {

        @Test
        @DisplayName("Upgrade $10→$30 on day 15/30 → 200 OK with exact values")
        void upgrade_basicToPremium() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("10", "30", 30, 15))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.credit").value(5.00))
                    .andExpect(jsonPath("$.charge").value(15.00))
                    .andExpect(jsonPath("$.netCharge").value(10.00))
                    .andExpect(jsonPath("$.remainingDays").value(15))
                    .andExpect(jsonPath("$.changeType").value("UPGRADE"))
                    .andExpect(jsonPath("$.message", containsStringIgnoringCase("upgrade")));
        }

        @Test
        @DisplayName("Downgrade $30→$10 → negative net charge")
        void downgrade_premiumToBasic() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("30", "10", 30, 15))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.netCharge").value(-10.00))
                    .andExpect(jsonPath("$.changeType").value("DOWNGRADE"))
                    .andExpect(jsonPath("$.message", containsStringIgnoringCase("downgrade")));
        }

        @Test
        @DisplayName("Same price → NO_CHANGE with $0.00 net")
        void noChange_samePrice() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("20", "20", 30, 10))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.netCharge").value(0.00))
                    .andExpect(jsonPath("$.changeType").value("NO_CHANGE"));
        }

        @Test
        @DisplayName("Response includes all expected fields")
        void responseShape() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("10", "30", 30, 15))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.credit").isNumber())
                    .andExpect(jsonPath("$.charge").isNumber())
                    .andExpect(jsonPath("$.netCharge").isNumber())
                    .andExpect(jsonPath("$.remainingDays").isNumber())
                    .andExpect(jsonPath("$.changeType").isString())
                    .andExpect(jsonPath("$.message").isString());
        }
    }

    // ── Validation Errors (400) ─────────────────────────────────────

    @Nested
    @DisplayName("Validation Errors — 400 Bad Request")
    class ValidationErrorTests {

        @Test
        @DisplayName("Empty body → 400 with field errors")
        void emptyBody() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Validation Failed"))
                    .andExpect(jsonPath("$.fieldErrors").isArray())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(4)));
        }

        @Test
        @DisplayName("Negative old plan price → 400")
        void negativeOldPrice() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("-5", "30", 30, 15))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0]", containsString("oldPlanPrice")));
        }

        @Test
        @DisplayName("Zero total days → 400")
        void zeroTotalDays() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("10", "30", 0, 1))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── Business Rule Errors (422) ──────────────────────────────────

    @Nested
    @DisplayName("Business Rule Violations — 422 Unprocessable Entity")
    class BusinessRuleErrorTests {

        @Test
        @DisplayName("dayOfChange == totalDays → 422")
        void dayEqualsTotalDays() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("10", "30", 30, 30))))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.error").value("Business Rule Violation"))
                    .andExpect(jsonPath("$.message", containsString("strictly less than")));
        }

        @Test
        @DisplayName("dayOfChange > totalDays → 422")
        void dayExceedsTotalDays() throws Exception {
            mockMvc.perform(post(PRORATE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(req("10", "30", 30, 35))))
                    .andExpect(status().isUnprocessableEntity());
        }
    }
}
