package travel.tripforge.payments.events;

import java.math.BigDecimal;
import java.time.Instant;

/** The payload of {@code payment.refunded}. */
public record PaymentRefundedEvent(
        String eventId,
        String refundId,
        String chargeId,
        String bookingId,
        String customerId,
        BigDecimal amount,
        String currency,
        String reason,
        Instant refundedAt) {
}
