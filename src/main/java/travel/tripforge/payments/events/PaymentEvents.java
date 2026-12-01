package travel.tripforge.payments.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import travel.tripforge.payments.charge.Charge;
import travel.tripforge.payments.charge.Refund;

import java.util.UUID;

/** Publishes payment.refunded, keyed by booking id. */
@Component
public class PaymentEvents {

    public static final String REFUNDED = "payment.refunded";

    private static final Logger log = LoggerFactory.getLogger(PaymentEvents.class);

    private final KafkaTemplate<String, Object> kafka;

    public PaymentEvents(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void refunded(Charge charge, Refund refund) {
        PaymentRefundedEvent event = new PaymentRefundedEvent(UUID.randomUUID().toString(),
                refund.getId().toString(), charge.getId().toString(), charge.getBookingId(), charge.getCustomerId(),
                refund.getAmount(), refund.getCurrency(), refund.getReason(), refund.getCreatedAt());
        kafka.send(REFUNDED, charge.getBookingId(), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error("could not publish {} for refund {}", REFUNDED, refund.getId(), error);
                    }
                });
    }
}
