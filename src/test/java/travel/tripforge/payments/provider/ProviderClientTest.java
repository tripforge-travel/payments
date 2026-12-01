package travel.tripforge.payments.provider;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ProviderClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ProviderClient client = new ProviderClient(builder, new ProviderProperties("http://provider/sim", "secret",
            Duration.ofSeconds(1), Duration.ofSeconds(2), 3));

    @Test
    void sendsTheApiKeyToTheProviderUrl() {
        server.expect(requestTo("http://provider/sim/charges"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer secret"))
                .andRespond(withSuccess("{\"id\":\"sim_ch_1\",\"outcome\":\"APPROVED\"}", MediaType.APPLICATION_JSON));

        var answer = client.charge(new ProviderClient.ChargeRequest("ch-1", BigDecimal.TEN, "GBP", "tok"));

        assertThat(answer.approved()).isTrue();
        server.verify();
    }

    @Test
    void providerErrorsSurface() {
        server.expect(requestTo("http://provider/sim/refunds")).andRespond(withServerError());

        assertThatThrownBy(() -> client.refund(new ProviderClient.RefundRequest("sim_ch_1", BigDecimal.TEN, "GBP", "ch-1")))
                .isInstanceOf(HttpServerErrorException.class);
    }
}
