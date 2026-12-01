package travel.tripforge.payments.provider;

import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Connect and read timeouts on the auto-configured RestClient.Builder (which keeps its metrics). */
@Configuration(proxyBeanMethods = false)
public class ProviderClientConfig {

    @Bean
    RestClientCustomizer providerTimeouts(ProviderProperties props) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(props.connectTimeout())
                .withReadTimeout(props.readTimeout());
        return builder -> builder.requestFactory(ClientHttpRequestFactories.get(settings));
    }
}
