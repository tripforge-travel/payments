package travel.tripforge.payments.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import travel.tripforge.payments.charge.Charge;
import travel.tripforge.payments.charge.ChargeRepository;
import travel.tripforge.payments.charge.Refund;
import travel.tripforge.payments.charge.RefundRepository;
import travel.tripforge.payments.events.PaymentEvents;
import travel.tripforge.payments.provider.ProviderClient;

import java.math.BigDecimal;
import java.util.UUID;

/** Charges and refunds the customer's card through the payment provider. */
@Service
public class PaymentService {

    public record NewCharge(String bookingId, String customerId, BigDecimal amount, String currency, String cardToken) {
    }

    public record NewRefund(UUID chargeId, BigDecimal amount, String reason) {
    }

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final ChargeRepository charges;
    private final RefundRepository refunds;
    private final ProviderClient provider;
    private final PaymentEvents events;

    public PaymentService(ChargeRepository charges, RefundRepository refunds, ProviderClient provider,
                          PaymentEvents events) {
        this.charges = charges;
        this.refunds = refunds;
        this.provider = provider;
        this.events = events;
    }

    public Charge charge(NewCharge request) {
        // recorded before the provider is called, so a charge in flight is never lost
        Charge charge = charges.save(Charge.pending(request.bookingId(), request.customerId(), request.amount(),
                request.currency()));
        ProviderClient.ChargeResponse answer;
        try {
            answer = provider.charge(new ProviderClient.ChargeRequest(charge.getId().toString(), request.amount(),
                    request.currency(), request.cardToken()));
        } catch (RestClientException e) {
            charge.failed("provider error: " + e.getMessage());
            charges.save(charge);
            log.warn("charge {} for booking {} failed at the provider: {}", charge.getId(), request.bookingId(),
                    e.toString());
            throw new ProviderException("payment provider error", charge.getId().toString(), e);
        }
        if (answer.approved()) {
            charge.approved(answer.id());
        } else {
            charge.declined(answer.id(), answer.declineCode());
        }
        return charges.save(charge);
    }

    public Charge get(UUID id) {
        return charges.findById(id).orElseThrow(() -> new NotFoundException("charge " + id + " not found"));
    }

    public Refund refund(NewRefund request) {
        Charge charge = get(request.chargeId());
        if (!charge.refundable()) {
            throw new ConflictException("charge " + charge.getId() + " is " + charge.getStatus() + " and cannot be refunded");
        }
        BigDecimal amount = request.amount() == null ? charge.remaining() : request.amount();
        if (amount.signum() <= 0 || amount.compareTo(charge.remaining()) > 0) {
            throw new ConflictException("refund of " + amount + " exceeds the " + charge.remaining() + " left on charge " + charge.getId());
        }
        ProviderClient.RefundResponse answer;
        try {
            answer = provider.refund(new ProviderClient.RefundRequest(charge.getProviderRef(), amount,
                    charge.getCurrency(), charge.getId().toString()));
        } catch (RestClientException e) {
            refunds.save(new Refund(charge.getId(), amount, charge.getCurrency(), Refund.FAILED, null, request.reason()));
            log.warn("refund of charge {} failed at the provider: {}", charge.getId(), e.toString());
            throw new ProviderException("payment provider error", charge.getId().toString(), e);
        }
        Refund refund = refunds.save(new Refund(charge.getId(), amount, charge.getCurrency(), Refund.SUCCEEDED,
                answer.id(), request.reason()));
        charge.refunded(amount);
        charges.save(charge);
        events.refunded(charge, refund);
        return refund;
    }
}
