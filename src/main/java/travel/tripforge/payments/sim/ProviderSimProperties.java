package travel.tripforge.payments.sim;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * provider-sim's behaviour: the share of charges declined, the share of answers that are slow and how
 * slow, and the latency of every answer.
 */
@ConfigurationProperties("provider-sim")
public record ProviderSimProperties(
        boolean enabled,
        String apiKey,
        double declineRate,
        double slowRate,
        Duration slowDelay,
        Duration latency) {
}
