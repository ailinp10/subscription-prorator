package com.teesnap.prorator.service;

import com.teesnap.prorator.dto.ProrationRequest;
import com.teesnap.prorator.dto.ProrationResponse;
import com.teesnap.prorator.exception.InvalidProrationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit tests for {@link ProrationService}.
 *
 * <p>Organised into nested classes by scenario category:
 * upgrades, downgrades, no-change, edge cases, and validation.</p>
 */
class ProrationServiceTest {

    private ProrationService service;

    @BeforeEach
    void setUp() {
        service = new ProrationService();
    }

    // ── Helper ──────────────────────────────────────────────────────

    private static ProrationRequest request(String oldPrice, String newPrice,
                                            int totalDays, int dayOfChange) {
        return new ProrationRequest(
                new BigDecimal(oldPrice), new BigDecimal(newPrice), totalDays, dayOfChange);
    }

    // ── Upgrade Scenarios ──────────────────────────────────────────

    @Nested
    @DisplayName("Upgrade Scenarios")
    class UpgradeTests {

        @Test
        @DisplayName("Acceptance test — Basic $10 → Premium $30 on day 15/30 → net $10.00")
        void acceptanceTest_basicToPremium() {
            ProrationResponse r = service.calculateProration(request("10", "30", 30, 15));

            assertAll("acceptance criteria",
                    () -> assertEquals(new BigDecimal("5.00"), r.getCredit(), "credit"),
                    () -> assertEquals(new BigDecimal("15.00"), r.getCharge(), "charge"),
                    () -> assertEquals(new BigDecimal("10.00"), r.getNetCharge(), "netCharge"),
                    () -> assertEquals("UPGRADE", r.getChangeType(), "changeType"),
                    () -> assertEquals(15, r.getRemainingDays(), "remainingDays"),
                    () -> assertNotNull(r.getMessage(), "message should not be null")
            );
        }

        @Test
        @DisplayName("Upgrade on day 1 of 30-day cycle")
        void upgradeOnFirstDay() {
            ProrationResponse r = service.calculateProration(request("10", "30", 30, 1));

            assertAll(
                    () -> assertEquals(new BigDecimal("9.67"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("29.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("19.33"), r.getNetCharge()),
                    () -> assertEquals("UPGRADE", r.getChangeType()),
                    () -> assertEquals(29, r.getRemainingDays())
            );
        }

        @Test
        @DisplayName("Free plan $0 → $15 on day 10/30 → credit $0, charge $10")
        void freeToPayedUpgrade() {
            ProrationResponse r = service.calculateProration(request("0", "15", 30, 10));

            assertAll(
                    () -> assertEquals(new BigDecimal("0.00"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("10.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("10.00"), r.getNetCharge()),
                    () -> assertEquals("UPGRADE", r.getChangeType())
            );
        }
    }

    // ── Downgrade Scenarios ────────────────────────────────────────

    @Nested
    @DisplayName("Downgrade Scenarios")
    class DowngradeTests {

        @Test
        @DisplayName("Premium $30 → Basic $10 on day 15/30 → net −$10.00")
        void downgrade_premiumToBasic() {
            ProrationResponse r = service.calculateProration(request("30", "10", 30, 15));

            assertAll(
                    () -> assertEquals(new BigDecimal("15.00"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("5.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("-10.00"), r.getNetCharge()),
                    () -> assertEquals("DOWNGRADE", r.getChangeType())
            );
        }

        @Test
        @DisplayName("Paid $20 → free $0 on day 20/30 → net refund")
        void downgrade_paidToFree() {
            ProrationResponse r = service.calculateProration(request("20", "0", 30, 20));

            assertAll(
                    () -> assertEquals(new BigDecimal("6.67"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("0.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("-6.67"), r.getNetCharge()),
                    () -> assertEquals("DOWNGRADE", r.getChangeType())
            );
        }
    }

    // ── No Change ──────────────────────────────────────────────────

    @Nested
    @DisplayName("No Change Scenarios")
    class NoChangeTests {

        @Test
        @DisplayName("Same price plan switch → net $0.00")
        void samePricePlanSwitch() {
            ProrationResponse r = service.calculateProration(request("20", "20", 30, 10));

            assertAll(
                    () -> assertEquals(new BigDecimal("0.00"), r.getNetCharge()),
                    () -> assertEquals("NO_CHANGE", r.getChangeType()),
                    () -> assertTrue(r.getMessage().contains("No price difference"))
            );
        }
    }

    // ── Edge Cases ─────────────────────────────────────────────────

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCaseTests {

        @Test
        @DisplayName("Switch on last possible day (day 29/30)")
        void lastDaySwitch() {
            ProrationResponse r = service.calculateProration(request("10", "30", 30, 29));

            assertAll(
                    () -> assertEquals(new BigDecimal("0.33"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("1.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("0.67"), r.getNetCharge()),
                    () -> assertEquals(1, r.getRemainingDays())
            );
        }

        @Test
        @DisplayName("31-day billing cycle produces positive net for upgrade")
        void thirtyOneDayCycle() {
            ProrationResponse r = service.calculateProration(request("10", "30", 31, 15));

            assertNotNull(r);
            assertTrue(r.getNetCharge().compareTo(BigDecimal.ZERO) > 0);
            assertEquals(16, r.getRemainingDays());
        }

        @Test
        @DisplayName("28-day billing cycle (February)")
        void twentyEightDayCycle() {
            ProrationResponse r = service.calculateProration(request("14", "28", 28, 14));

            assertAll(
                    () -> assertEquals(new BigDecimal("7.00"), r.getCredit()),
                    () -> assertEquals(new BigDecimal("14.00"), r.getCharge()),
                    () -> assertEquals(new BigDecimal("7.00"), r.getNetCharge()),
                    () -> assertEquals(14, r.getRemainingDays())
            );
        }
    }

    // ── Parameterized Tests ────────────────────────────────────────

    @Nested
    @DisplayName("Parameterized Calculations")
    class ParameterizedTests {

        @ParameterizedTest(name = "${0}→${1}, day {3}/{2} → net ${4}")
        @CsvSource({
                "10.00, 30.00, 30, 15, 10.00",
                "30.00, 10.00, 30, 15, -10.00",
                "20.00, 20.00, 30, 10, 0.00",
                "0.00,  15.00, 30, 10, 10.00",
                "10.00, 30.00, 30, 29, 0.67",
                "10.00, 30.00, 30,  1, 19.33"
        })
        @DisplayName("Proration net charge is correct")
        void netChargeShouldBeCorrect(String oldPrice, String newPrice,
                                      int totalDays, int day, String expectedNet) {
            ProrationResponse r = service.calculateProration(
                    request(oldPrice.trim(), newPrice.trim(), totalDays, day));

            assertEquals(new BigDecimal(expectedNet), r.getNetCharge(),
                    "Net charge mismatch for $%s→$%s on day %d/%d"
                            .formatted(oldPrice, newPrice, day, totalDays));
        }
    }

    // ── Validation ─────────────────────────────────────────────────

    @Nested
    @DisplayName("Business Rule Validation")
    class ValidationTests {

        @Test
        @DisplayName("dayOfChange == totalDays → InvalidProrationException")
        void shouldThrowWhenDayEqualsTotal() {
            ProrationRequest req = request("10", "30", 30, 30);
            InvalidProrationException ex = assertThrows(
                    InvalidProrationException.class,
                    () -> service.calculateProration(req));
            assertTrue(ex.getMessage().contains("strictly less than"));
        }

        @Test
        @DisplayName("dayOfChange > totalDays → InvalidProrationException")
        void shouldThrowWhenDayExceedsTotal() {
            ProrationRequest req = request("10", "30", 30, 35);
            assertThrows(InvalidProrationException.class,
                    () -> service.calculateProration(req));
        }
    }

    // ── Message Content ────────────────────────────────────────────

    @Nested
    @DisplayName("Response Message Content")
    class MessageTests {

        @Test
        @DisplayName("Upgrade message contains 'upgrade'")
        void upgradeMessage() {
            ProrationResponse r = service.calculateProration(request("10", "30", 30, 15));
            assertTrue(r.getMessage().toLowerCase().contains("upgrade"));
        }

        @Test
        @DisplayName("Downgrade message contains 'downgrade'")
        void downgradeMessage() {
            ProrationResponse r = service.calculateProration(request("30", "10", 30, 15));
            assertTrue(r.getMessage().toLowerCase().contains("downgrade"));
        }
    }
}
