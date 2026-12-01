package travel.tripforge.payments.web;

import travel.tripforge.payments.charge.Refund;

import java.math.BigDecimal;
import java.time.Instant;

public record RefundView(String id, String chargeId, BigDecimal amount, String currency, String status,
                         String reason, Instant createdAt) {

    static RefundView of(Refund r) {
        return new RefundView(r.getId().toString(), r.getChargeId().toString(), r.getAmount(), r.getCurrency(),
                r.getStatus(), r.getReason(), r.getCreatedAt());
    }
}
