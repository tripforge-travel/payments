package travel.tripforge.payments.charge;

public enum ChargeStatus {
    /** Sent to the provider, no answer yet. */
    PENDING,
    APPROVED,
    DECLINED,
    /** The provider could not be reached or answered with an error. */
    FAILED,
    PARTIALLY_REFUNDED,
    REFUNDED
}
