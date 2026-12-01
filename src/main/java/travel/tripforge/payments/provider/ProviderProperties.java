package travel.tripforge.payments.provider;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Where the payment provider is ({@code PROVIDER_URL}), the API key payments presents to it, the timeouts
 * of a call and how many attempts a call that times out or loses its connection gets.
 */
@ConfigurationProperties("payments.provider")
public record ProviderProperties(
        String url,
        String apiKey,
        @DefaultValue("1s") Duration connectTimeout,
        @DefaultValue("2s") Duration readTimeout,
        @DefaultValue("3") int maxAttempts) {
}
