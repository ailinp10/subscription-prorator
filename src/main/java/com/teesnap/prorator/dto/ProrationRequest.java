package com.teesnap.prorator.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable request DTO for subscription proration calculations.
 *
 * <p>All monetary values use {@link BigDecimal} to avoid floating-point
 * precision errors inherent to {@code double}/{@code float}.</p>
 *
 * <h3>Proration Formula</h3>
 * <pre>
 *   remainingDays = totalDaysInCycle − dayOfChange
 *   credit        = (remainingDays / totalDaysInCycle) × oldPlanPrice
 *   charge        = (remainingDays / totalDaysInCycle) × newPlanPrice
 *   netCharge     = charge − credit
 * </pre>
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
public final class ProrationRequest {

    /** Monthly price of the current (old) subscription plan in dollars. */
    @NotNull(message = "Old plan price is required")
    @DecimalMin(value = "0.00", message = "Old plan price must be non-negative")
    private BigDecimal oldPlanPrice;

    /** Monthly price of the target (new) subscription plan in dollars. */
    @NotNull(message = "New plan price is required")
    @DecimalMin(value = "0.00", message = "New plan price must be non-negative")
    private BigDecimal newPlanPrice;

    /** Total number of days in the current billing cycle (1–366). */
    @NotNull(message = "Total days in cycle is required")
    @Min(value = 1, message = "Total days in cycle must be at least 1")
    @Max(value = 366, message = "Total days in cycle cannot exceed 366")
    private Integer totalDaysInCycle;

    /** The 1-based day within the billing cycle on which the plan change occurs. */
    @NotNull(message = "Day of change is required")
    @Min(value = 1, message = "Day of change must be at least 1")
    private Integer dayOfChange;

    /** Required by Jackson for deserialization. */
    public ProrationRequest() {
    }

    /**
     * Constructs a fully-populated proration request.
     *
     * @param oldPlanPrice     monthly price of the current plan (non-negative)
     * @param newPlanPrice     monthly price of the new plan (non-negative)
     * @param totalDaysInCycle total days in the billing cycle (1–366)
     * @param dayOfChange      1-based day of the plan switch
     */
    public ProrationRequest(BigDecimal oldPlanPrice, BigDecimal newPlanPrice,
                            Integer totalDaysInCycle, Integer dayOfChange) {
        this.oldPlanPrice = oldPlanPrice;
        this.newPlanPrice = newPlanPrice;
        this.totalDaysInCycle = totalDaysInCycle;
        this.dayOfChange = dayOfChange;
    }

    public BigDecimal getOldPlanPrice() {
        return oldPlanPrice;
    }

    public void setOldPlanPrice(BigDecimal oldPlanPrice) {
        this.oldPlanPrice = oldPlanPrice;
    }

    public BigDecimal getNewPlanPrice() {
        return newPlanPrice;
    }

    public void setNewPlanPrice(BigDecimal newPlanPrice) {
        this.newPlanPrice = newPlanPrice;
    }

    public Integer getTotalDaysInCycle() {
        return totalDaysInCycle;
    }

    public void setTotalDaysInCycle(Integer totalDaysInCycle) {
        this.totalDaysInCycle = totalDaysInCycle;
    }

    public Integer getDayOfChange() {
        return dayOfChange;
    }

    public void setDayOfChange(Integer dayOfChange) {
        this.dayOfChange = dayOfChange;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProrationRequest that)) return false;
        return Objects.equals(oldPlanPrice, that.oldPlanPrice)
                && Objects.equals(newPlanPrice, that.newPlanPrice)
                && Objects.equals(totalDaysInCycle, that.totalDaysInCycle)
                && Objects.equals(dayOfChange, that.dayOfChange);
    }

    @Override
    public int hashCode() {
        return Objects.hash(oldPlanPrice, newPlanPrice, totalDaysInCycle, dayOfChange);
    }

    @Override
    public String toString() {
        return "ProrationRequest{oldPlanPrice=%s, newPlanPrice=%s, totalDaysInCycle=%d, dayOfChange=%d}"
                .formatted(oldPlanPrice, newPlanPrice, totalDaysInCycle, dayOfChange);
    }
}
