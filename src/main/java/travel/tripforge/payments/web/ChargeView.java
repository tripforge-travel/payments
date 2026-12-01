package travel.tripforge.payments.web;

import travel.tripforge.payments.charge.Charge;

import java.math.BigDecimal;
import java.time.Instant;

public record ChargeView(String id, String bookingId, String customerId, BigDecimal amount, String currency,
                         String status, BigDecimal refundedAmount, String declineCode, Instant createdAt,
                         Instant updatedAt) {

    static ChargeView of(Charge c) {
        return new ChargeView(c.getId().toString(), c.getBookingId(), c.getCustomerId(), c.getAmount(),
                c.getCurrency(), c.getStatus().name(), c.getRefundedAmount(), c.getDeclineCode(), c.getCreatedAt(),
                c.getUpdatedAt());
    }
}
