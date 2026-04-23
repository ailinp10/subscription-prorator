Feature: Subscription Proration Calculation
  As a subscription service manager
  I want the system to automatically calculate the prorated refund or upgrade cost
  So that billing is accurate and fair when a user changes plans mid-month

  Background:
    Given the billing cycle has a known number of total days

  # ── Upgrade Scenarios ──────────────────────────────────────────────

  Scenario: Upgrade from Basic to Premium mid-cycle
    Given a user is on the "Basic" plan at $10.00/month
    And the billing cycle is 30 days
    When the user switches to the "Premium" plan at $30.00/month on day 15
    Then the credit for the old plan should be $5.00
    And the charge for the new plan should be $15.00
    And the net charge should be $10.00
    And the change type should be "UPGRADE"

  Scenario: Upgrade on the first day of the cycle
    Given a user is on a plan at $10.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $30.00/month on day 1
    Then the credit for the old plan should be $9.67
    And the charge for the new plan should be $29.00
    And the net charge should be $19.33
    And the change type should be "UPGRADE"

  # ── Downgrade Scenarios ────────────────────────────────────────────

  Scenario: Downgrade from Premium to Basic mid-cycle
    Given a user is on the "Premium" plan at $30.00/month
    And the billing cycle is 30 days
    When the user switches to the "Basic" plan at $10.00/month on day 15
    Then the credit for the old plan should be $15.00
    And the charge for the new plan should be $5.00
    And the net charge should be -$10.00
    And the change type should be "DOWNGRADE"

  # ── Edge Cases ─────────────────────────────────────────────────────

  Scenario: Switch to same-priced plan
    Given a user is on a plan at $20.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $20.00/month on day 10
    Then the net charge should be $0.00
    And the change type should be "NO_CHANGE"

  Scenario: Switch on the last day of the cycle
    Given a user is on a plan at $10.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $30.00/month on day 29
    Then the credit for the old plan should be $0.33
    And the charge for the new plan should be $1.00
    And the net charge should be $0.67
    And the change type should be "UPGRADE"

  Scenario: Invalid — day of change equals total days
    Given a user is on a plan at $10.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $30.00/month on day 30
    Then the system should return a validation error

  Scenario: Invalid — day of change exceeds total days
    Given a user is on a plan at $10.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $30.00/month on day 35
    Then the system should return a validation error

  Scenario: Free plan upgrade
    Given a user is on a free plan at $0.00/month
    And the billing cycle is 30 days
    When the user switches to a plan at $15.00/month on day 10
    Then the credit for the old plan should be $0.00
    And the charge for the new plan should be $10.00
    And the net charge should be $10.00
    And the change type should be "UPGRADE"

