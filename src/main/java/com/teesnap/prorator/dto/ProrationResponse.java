package com.teesnap.prorator.dto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Response DTO containing the full proration breakdown.
 *
 * <p>All monetary amounts are rounded to two decimal places using
 * {@link java.math.RoundingMode#HALF_UP HALF_UP} rounding.</p>
 *
 * <ul>
 *   <li><b>Positive</b> {@code netCharge} → user owes money (upgrade).</li>
 *   <li><b>Negative</b> {@code netCharge} → user receives a refund (downgrade).</li>
 *   <li><b>Zero</b> {@code netCharge} → plans cost the same.</li>
 * </ul>
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
public final class ProrationResponse {

    /** Credit for the unused portion of the old plan. */
    private BigDecimal credit;

    /** Charge for the remaining portion of the new plan. */
    private BigDecimal charge;

    /** Net billing amount ({@code charge − credit}). Negative indicates a refund. */
    private BigDecimal netCharge;

    /** Number of remaining days in the billing cycle after the switch. */
    private int remainingDays;

    /** Direction of the plan change: {@code UPGRADE}, {@code DOWNGRADE}, or {@code NO_CHANGE}. */
    private String changeType;

    /** Human-readable summary of the proration calculation. */
    private String message;

    /** Required by Jackson for serialization. */
    public ProrationResponse() {
    }

    /**
     * Constructs a fully-populated proration response.
     *
     * @param credit        credit for unused old-plan days
     * @param charge        charge for remaining new-plan days
     * @param netCharge     net billing amount (charge − credit)
     * @param remainingDays number of days remaining in the cycle
     * @param changeType    direction of the plan change
     * @param message       human-readable summary
     */
    public ProrationResponse(BigDecimal credit, BigDecimal charge, BigDecimal netCharge,
                             int remainingDays, String changeType, String message) {
        this.credit = credit;
        this.charge = charge;
        this.netCharge = netCharge;
        this.remainingDays = remainingDays;
        this.changeType = changeType;
        this.message = message;
    }

    // ── Accessors ───────────────────────────────────────────────────

    public BigDecimal getCredit() { return credit; }
    public void setCredit(BigDecimal credit) { this.credit = credit; }

    public BigDecimal getCharge() { return charge; }
    public void setCharge(BigDecimal charge) { this.charge = charge; }

    public BigDecimal getNetCharge() { return netCharge; }
    public void setNetCharge(BigDecimal netCharge) { this.netCharge = netCharge; }

    public int getRemainingDays() { return remainingDays; }
    public void setRemainingDays(int remainingDays) { this.remainingDays = remainingDays; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    // ── Object contract ─────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProrationResponse that)) return false;
        return remainingDays == that.remainingDays
                && Objects.equals(credit, that.credit)
                && Objects.equals(charge, that.charge)
                && Objects.equals(netCharge, that.netCharge)
                && Objects.equals(changeType, that.changeType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(credit, charge, netCharge, remainingDays, changeType);
    }

    @Override
    public String toString() {
        return "ProrationResponse{credit=%s, charge=%s, netCharge=%s, remainingDays=%d, changeType='%s'}"
                .formatted(credit, charge, netCharge, remainingDays, changeType);
    }
}
