package travel.tripforge.payments.sim;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.Iterator;
import java.util.function.DoubleSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderSimControllerTest {

    private static DoubleSupplier rolls(Double... values) {
        Iterator<Double> it = Arrays.asList(values).iterator();
        return it::next;
    }

    private static ProviderSimProperties props(double declineRate, double slowRate, Duration slowDelay) {
        return new ProviderSimProperties(true, "key", declineRate, slowRate, slowDelay, Duration.ZERO);
    }

    private static final ProviderSimController.SimChargeRequest VISA =
            new ProviderSimController.SimChargeRequest("ch-1", BigDecimal.TEN, "GBP", "tok_visa");

    @Test
    void approvesAboveTheDeclineRate() {
        // first roll: slow? (no), second roll: decline? (no)
        var sim = new ProviderSimController(props(0.05, 0.02, Duration.ofSeconds(3)), rolls(0.5, 0.5));

        assertThat(sim.charge("Bearer key", VISA).outcome()).isEqualTo("APPROVED");
    }

    @Test
    void declinesBelowTheDeclineRate() {
        var sim = new ProviderSimController(props(0.05, 0.02, Duration.ofSeconds(3)), rolls(0.5, 0.01));

        var answer = sim.charge("Bearer key", VISA);

        assertThat(answer.outcome()).isEqualTo("DECLINED");
        assertThat(answer.declineCode()).isNotBlank();
    }

    @Test
    void alwaysDeclinesTheDeclineToken() {
        var sim = new ProviderSimController(props(0, 0, null), rolls(0.9, 0.9));

        var answer = sim.charge("Bearer key",
                new ProviderSimController.SimChargeRequest("ch-1", BigDecimal.TEN, "GBP", "tok_decline"));

        assertThat(answer.outcome()).isEqualTo("DECLINED");
    }

    @Test
    void answersSlowlyBelowTheSlowRate() {
        var sim = new ProviderSimController(props(0, 0.5, Duration.ofMillis(200)), rolls(0.1, 0.9));

        long started = System.nanoTime();
        sim.charge("Bearer key", VISA);

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isGreaterThanOrEqualTo(Duration.ofMillis(200));
    }

    @Test
    void rejectsAWrongApiKey() {
        var sim = new ProviderSimController(props(0, 0, null), rolls(0.9, 0.9));

        assertThatThrownBy(() -> sim.charge("Bearer wrong", VISA)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void refundsSucceed() {
        var sim = new ProviderSimController(props(0, 0, null), rolls(0.9));

        assertThat(sim.refund("Bearer key",
                new ProviderSimController.SimRefundRequest("sim_ch_1", BigDecimal.TEN, "GBP", "ch-1")).outcome())
                .isEqualTo("SUCCEEDED");
    }
}
