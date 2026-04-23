package com.teesnap.prorator.model;

/**
 * Enumeration representing the direction of a subscription plan change.
 *
 * @author Teesnap Development
 * @version 1.0.0
 */
public enum ChangeType {

    /** New plan costs more than the old plan. */
    UPGRADE,

    /** New plan costs less than the old plan. */
    DOWNGRADE,

    /** Old and new plan have the same price. */
    NO_CHANGE
}

