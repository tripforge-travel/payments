package travel.tripforge.payments.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** {@code amount} is optional: without it the rest of the charge is refunded. */
public record RefundRequest(@NotNull UUID chargeId, @DecimalMin("0.01") BigDecimal amount, String reason) {
}
