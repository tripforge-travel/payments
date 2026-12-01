package travel.tripforge.payments;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole app on H2, with payments calling its own provider-sim over HTTP through the provider URL,
 * exactly as it does in a test environment.
 */
@AutoConfigureObservability
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:payments;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "payments.provider.api-key=test-key",
        "provider-sim.api-key=test-key",
        "provider-sim.decline-rate=0",
        "provider-sim.slow-rate=0",
        "provider-sim.latency=0ms"
})
class PaymentsApplicationTest {

    private static final int PORT = freePort();

    @DynamicPropertySource
    static void ports(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> PORT);
        registry.add("payments.provider.url", () -> "http://localhost:" + PORT + "/sim");
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Autowired
    TestRestTemplate http;

    @MockBean
    KafkaTemplate<String, Object> kafka;

    @Test
    @SuppressWarnings("unchecked")
    void chargesThroughTheSimulatedProvider() {
        Map<String, Object> approved = http.postForObject("/charges", Map.of("bookingId", "b-1", "customerId", "cust-1",
                "amount", 99.5, "currency", "GBP", "cardToken", "tok_visa"), Map.class);
        Map<String, Object> declined = http.postForObject("/charges", Map.of("bookingId", "b-2", "customerId", "cust-1",
                "amount", 99.5, "currency", "GBP", "cardToken", "tok_decline"), Map.class);

        assertThat(approved).containsEntry("status", "APPROVED");
        assertThat(declined).containsEntry("status", "DECLINED");
        assertThat(http.getForObject("/charges/" + approved.get("id"), Map.class)).containsEntry("status", "APPROVED");
    }

    @Test
    void exposesHealthProbesAndPrometheus() {
        assertThat(http.getForEntity("/actuator/health/readiness", String.class).getStatusCode().value()).isEqualTo(200);
        assertThat(http.getForObject("/actuator/prometheus", String.class)).contains("hikaricp_connections");
    }
}
