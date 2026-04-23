package com.teesnap.prorator.service;

import com.teesnap.prorator.dto.ProrationRequest;
import com.teesnap.prorator.dto.ProrationResponse;
import com.teesnap.prorator.exception.InvalidProrationException;
import com.teesnap.prorator.model.ChangeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Core service that performs prorated billing calculations when a subscriber
 * switches plans mid-billing-cycle.
 *
 * <h3>Proration Formula</h3>
 * <pre>
 *   remainingDays = totalDaysInCycle − dayOfChange
 *   credit        = (remainingDays / totalDaysInCycle) × oldPlanPrice
 *   charge        = (remainingDays / totalDaysInCycle) × newPlanPrice
 *   netCharge     = charge − credit
 * </pre>
 *
 * <p>All intermediate arithmetic uses a scale of {@value #CALCULATION_SCALE}
 * digits to minimize rounding drift; final monetary results are rounded to
 * {@value #MONETARY_SCALE} decimal places using {@link RoundingMode#HALF_UP}.</p>
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
@Service
public class ProrationService {

    private static final Logger log = LoggerFactory.getLogger(ProrationService.class);

    /** Internal precision scale for intermediate division results. */
    private static final int CALCULATION_SCALE = 10;

    /** Final monetary output scale (2 decimal places = cents). */
    private static final int MONETARY_SCALE = 2;

    /** Rounding mode used for all monetary rounding. */
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    /**
     * Calculates the prorated credit, charge, and net amount for a plan switch.
     *
     * @param request validated proration request
     * @return a {@link ProrationResponse} containing the full breakdown
     * @throws InvalidProrationException if {@code dayOfChange >= totalDaysInCycle}
     */
    public ProrationResponse calculateProration(ProrationRequest request) {
        log.info("Calculating proration — {}", request);

        validateBusinessRules(request);

        BigDecimal oldPrice   = request.getOldPlanPrice();
        BigDecimal newPrice   = request.getNewPlanPrice();
        BigDecimal totalDays  = BigDecimal.valueOf(request.getTotalDaysInCycle());
        int remainingDaysInt  = request.getTotalDaysInCycle() - request.getDayOfChange();
        BigDecimal remaining  = BigDecimal.valueOf(remainingDaysInt);

        BigDecimal dailyFraction = remaining.divide(totalDays, CALCULATION_SCALE, ROUNDING_MODE);

        BigDecimal credit    = dailyFraction.multiply(oldPrice).setScale(MONETARY_SCALE, ROUNDING_MODE);
        BigDecimal charge    = dailyFraction.multiply(newPrice).setScale(MONETARY_SCALE, ROUNDING_MODE);
        BigDecimal netCharge = charge.subtract(credit).setScale(MONETARY_SCALE, ROUNDING_MODE);

        ChangeType changeType = determineChangeType(oldPrice, newPrice);
        String message = buildMessage(credit, charge, netCharge, changeType);

        log.info("Proration result — credit={}, charge={}, netCharge={}, type={}, remainingDays={}",
                credit, charge, netCharge, changeType, remainingDaysInt);

        return new ProrationResponse(credit, charge, netCharge, remainingDaysInt,
                changeType.name(), message);
    }

    // ── Private helpers ─────────────────────────────────────────────

    /**
     * Validates constraints that cannot be expressed with annotations alone.
     *
     * @param request the proration request
     * @throws InvalidProrationException if dayOfChange ≥ totalDaysInCycle
     */
    private void validateBusinessRules(ProrationRequest request) {
        if (request.getDayOfChange() >= request.getTotalDaysInCycle()) {
            throw new InvalidProrationException(
                    "Day of change (%d) must be strictly less than total days in cycle (%d)"
                            .formatted(request.getDayOfChange(), request.getTotalDaysInCycle()));
        }
    }

    /**
     * Determines the direction of the plan change by comparing prices.
     *
     * @param oldPrice current plan price
     * @param newPrice target plan price
     * @return the corresponding {@link ChangeType}
     */
    private ChangeType determineChangeType(BigDecimal oldPrice, BigDecimal newPrice) {
        int cmp = newPrice.compareTo(oldPrice);
        if (cmp > 0) return ChangeType.UPGRADE;
        if (cmp < 0) return ChangeType.DOWNGRADE;
        return ChangeType.NO_CHANGE;
    }

    /**
     * Builds a human-readable summary of the proration outcome.
     *
     * @param credit     credit for unused old-plan days
     * @param charge     charge for remaining new-plan days
     * @param netCharge  net billing amount
     * @param changeType direction of the change
     * @return formatted message string
     */
    private String buildMessage(BigDecimal credit, BigDecimal charge,
                                BigDecimal netCharge, ChangeType changeType) {
        return switch (changeType) {
            case UPGRADE -> String.format(
                    "Plan upgrade: Credit $%.2f for unused old plan, "
                            + "Charge $%.2f for new plan. Net charge: $%.2f",
                    credit, charge, netCharge);
            case DOWNGRADE -> String.format(
                    "Plan downgrade: Credit $%.2f for unused old plan, "
                            + "Charge $%.2f for new plan. Net refund: $%.2f",
                    credit, charge, netCharge.abs());
            case NO_CHANGE -> "No price difference between plans. Net charge: $0.00";
        };
    }
}

