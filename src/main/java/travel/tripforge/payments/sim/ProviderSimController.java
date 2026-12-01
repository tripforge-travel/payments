package travel.tripforge.payments.sim;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * provider-sim: answers like the external payment provider, for test environments. Approves most charges,
 * declines a configured share, and answers a configured share slowly. Card token {@code tok_decline}
 * is always declined.
 */
@RestController
@RequestMapping("/sim")
@ConditionalOnProperty(prefix = "provider-sim", name = "enabled", havingValue = "true")
public class ProviderSimController {

    public record SimChargeRequest(String reference, BigDecimal amount, String currency, String cardToken) {
    }

    public record SimChargeResponse(String id, String outcome, String declineCode) {
    }

    public record SimRefundRequest(String chargeRef, BigDecimal amount, String currency, String reference) {
    }

    public record SimRefundResponse(String id, String outcome) {
    }

    private static final String[] DECLINE_CODES = {"insufficient_funds", "do_not_honor", "card_expired"};

    private final ProviderSimProperties props;
    private final DoubleSupplier random;

    @Autowired
    public ProviderSimController(ProviderSimProperties props) {
        this(props, () -> ThreadLocalRandom.current().nextDouble());
    }

    ProviderSimController(ProviderSimProperties props, DoubleSupplier random) {
        this.props = props;
        this.random = random;
    }

    @PostMapping("/charges")
    public SimChargeResponse charge(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                    @RequestBody SimChargeRequest request) {
        authorize(auth);
        delay();
        String id = "sim_ch_" + UUID.randomUUID();
        double roll = random.getAsDouble();
        if ("tok_decline".equals(request.cardToken()) || roll < props.declineRate()) {
            return new SimChargeResponse(id, "DECLINED",
                    DECLINE_CODES[(int) (roll * 1000) % DECLINE_CODES.length]);
        }
        return new SimChargeResponse(id, "APPROVED", null);
    }

    @PostMapping("/refunds")
    public SimRefundResponse refund(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                    @RequestBody SimRefundRequest request) {
        authorize(auth);
        delay();
        return new SimRefundResponse("sim_rf_" + UUID.randomUUID(), "SUCCEEDED");
    }

    private void authorize(String auth) {
        String key = props.apiKey();
        if (key != null && !key.isBlank() && !("Bearer " + key).equals(auth)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid API key");
        }
    }

    private void delay() {
        Duration wait = props.latency() == null ? Duration.ZERO : props.latency();
        if (props.slowDelay() != null && random.getAsDouble() < props.slowRate()) {
            wait = wait.plus(props.slowDelay());
        }
        if (wait.isZero()) {
            return;
        }
        try {
            Thread.sleep(wait.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
