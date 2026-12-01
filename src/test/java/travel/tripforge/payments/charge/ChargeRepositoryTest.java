package travel.tripforge.payments.charge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the Flyway migrations on H2 and stores a charge and its refund. */
@DataJpaTest
class ChargeRepositoryTest {

    @Autowired
    ChargeRepository charges;

    @Autowired
    RefundRepository refunds;

    @Test
    void storesChargesAndRefunds() {
        Charge c = Charge.pending("b-1", "cust-1", new BigDecimal("80.00"), "EUR");
        c.approved("sim_ch_1");
        c = charges.saveAndFlush(c);
        refunds.saveAndFlush(new Refund(c.getId(), new BigDecimal("80.00"), "EUR", Refund.SUCCEEDED, "sim_rf_1", "test"));

        assertThat(charges.findByBookingId("b-1")).hasSize(1);
        assertThat(refunds.findByChargeId(c.getId())).singleElement()
                .extracting(Refund::getProviderRef).isEqualTo("sim_rf_1");
    }
}
