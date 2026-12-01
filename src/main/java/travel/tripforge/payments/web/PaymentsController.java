package travel.tripforge.payments.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.payments.service.PaymentService;

import java.util.UUID;

@RestController
public class PaymentsController {

    private final PaymentService payments;

    public PaymentsController(PaymentService payments) {
        this.payments = payments;
    }

    /** 201 with the charge; {@code status} is APPROVED or DECLINED. 502 when the provider fails. */
    @PostMapping("/charges")
    @ResponseStatus(HttpStatus.CREATED)
    public ChargeView charge(@Valid @RequestBody ChargeRequest request) {
        return ChargeView.of(payments.charge(new PaymentService.NewCharge(request.bookingId(), request.customerId(),
                request.amount(), request.currency(), request.cardToken())));
    }

    @GetMapping("/charges/{id}")
    public ChargeView get(@PathVariable UUID id) {
        return ChargeView.of(payments.get(id));
    }

    @PostMapping("/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    public RefundView refund(@Valid @RequestBody RefundRequest request) {
        return RefundView.of(payments.refund(new PaymentService.NewRefund(request.chargeId(), request.amount(),
                request.reason())));
    }
}
