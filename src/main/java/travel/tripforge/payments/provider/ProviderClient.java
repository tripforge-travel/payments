package travel.tripforge.payments.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.function.Supplier;

/**
 * The payment provider's API (charges and refunds), called over HTTP at {@code PROVIDER_URL}. A call that times
 * out or loses its connection is made again, up to {@code payments.provider.max-attempts} in all.
 */
@Component
public class ProviderClient {

    public record ChargeRequest(String reference, BigDecimal amount, String currency, String cardToken) {
    }

    public record ChargeResponse(String id, String outcome, String declineCode) {
        public boolean approved() {
            return "APPROVED".equalsIgnoreCase(outcome);
        }
    }

    public record RefundRequest(String chargeRef, BigDecimal amount, String currency, String reference) {
    }

    public record RefundResponse(String id, String outcome) {
    }

    private static final Logger log = LoggerFactory.getLogger(ProviderClient.class);

    private final RestClient client;
    private final int maxAttempts;

    public ProviderClient(RestClient.Builder builder, ProviderProperties props) {
        this.maxAttempts = Math.max(1, props.maxAttempts());
        RestClient.Builder b = builder.clone()
                .baseUrl(props.url())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
        if (props.apiKey() != null && !props.apiKey().isBlank()) {
            b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey());
        }
        this.client = b.build();
    }

    public ChargeResponse charge(ChargeRequest request) {
        return withAttempts("charge " + request.reference(), () -> client.post()
                .uri("/charges")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(ChargeResponse.class));
    }

    public RefundResponse refund(RefundRequest request) {
        return withAttempts("refund " + request.reference(), () -> client.post()
                .uri("/refunds")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RefundResponse.class));
    }

    private <T> T withAttempts(String call, Supplier<T> request) {
        for (int attempt = 1; ; attempt++) {
            try {
                return request.get();
            } catch (ResourceAccessException e) {
                if (attempt >= maxAttempts) {
                    throw e;
                }
                log.warn("provider {} attempt {} of {} failed, trying again: {}", call, attempt, maxAttempts,
                        e.getMessage());
            }
        }
    }
}
