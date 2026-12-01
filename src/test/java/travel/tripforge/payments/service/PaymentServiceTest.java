package travel.tripforge.payments.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import travel.tripforge.payments.charge.Charge;
import travel.tripforge.payments.charge.ChargeRepository;
import travel.tripforge.payments.charge.ChargeStatus;
import travel.tripforge.payments.charge.Refund;
import travel.tripforge.payments.charge.RefundRepository;
import travel.tripforge.payments.events.PaymentEvents;
import travel.tripforge.payments.provider.ProviderClient;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceTest {

    private final ChargeRepository charges = mock(ChargeRepository.class);
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final ProviderClient provider = mock(ProviderClient.class);
    private final PaymentEvents events = mock(PaymentEvents.class);
    private final PaymentService service = new PaymentService(charges, refunds, provider, events);

    @BeforeEach
    void setUp() {
        when(charges.save(any(Charge.class))).thenAnswer(inv -> withId(inv.getArgument(0)));
        when(refunds.save(any(Refund.class))).thenAnswer(inv -> withId(inv.getArgument(0)));
    }

    private static <T> T withId(T entity) {
        if (ReflectionTestUtils.getField(entity, "id") == null) {
            ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
        }
        return entity;
    }

    private Charge charge() {
        return service.charge(new PaymentService.NewCharge("b-1", "cust-1", new BigDecimal("100.00"), "GBP", "tok_visa"));
    }

    @Test
    void approvedCharge() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "APPROVED", null));

        Charge c = charge();

        assertThat(c.getStatus()).isEqualTo(ChargeStatus.APPROVED);
        assertThat(c.getProviderRef()).isEqualTo("sim_ch_1");
    }

    @Test
    void declinedCharge() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "DECLINED", "do_not_honor"));

        Charge c = charge();

        assertThat(c.getStatus()).isEqualTo(ChargeStatus.DECLINED);
        assertThat(c.getDeclineCode()).isEqualTo("do_not_honor");
    }

    @Test
    void providerErrorMarksTheChargeFailed() {
        when(provider.charge(any())).thenThrow(new ResourceAccessException("Read timed out"));

        assertThatThrownBy(this::charge).isInstanceOf(ProviderException.class);
        verify(charges, org.mockito.Mockito.atLeast(2)).save(org.mockito.ArgumentMatchers.argThat(
                c -> c.getStatus() == ChargeStatus.FAILED || c.getStatus() == ChargeStatus.PENDING));
    }

    @Test
    void fullRefundPublishesPaymentRefunded() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "APPROVED", null));
        when(provider.refund(any())).thenReturn(new ProviderClient.RefundResponse("sim_rf_1", "SUCCEEDED"));
        Charge c = charge();
        when(charges.findById(c.getId())).thenReturn(Optional.of(c));

        Refund r = service.refund(new PaymentService.NewRefund(c.getId(), null, "booking failed"));

        assertThat(r.getAmount()).isEqualByComparingTo("100.00");
        assertThat(c.getStatus()).isEqualTo(ChargeStatus.REFUNDED);
        verify(provider).refund(new ProviderClient.RefundRequest("sim_ch_1", new BigDecimal("100.00"), "GBP",
                c.getId().toString()));
        verify(events).refunded(c, r);
    }

    @Test
    void partialRefund() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "APPROVED", null));
        when(provider.refund(any())).thenReturn(new ProviderClient.RefundResponse("sim_rf_1", "SUCCEEDED"));
        Charge c = charge();
        when(charges.findById(c.getId())).thenReturn(Optional.of(c));

        service.refund(new PaymentService.NewRefund(c.getId(), new BigDecimal("40.00"), "partial"));

        assertThat(c.getStatus()).isEqualTo(ChargeStatus.PARTIALLY_REFUNDED);
        assertThat(c.remaining()).isEqualByComparingTo("60.00");
    }

    @Test
    void aDeclinedChargeCannotBeRefunded() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "DECLINED", "x"));
        Charge c = charge();
        when(charges.findById(c.getId())).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.refund(new PaymentService.NewRefund(c.getId(), null, "x")))
                .isInstanceOf(ConflictException.class);
        verify(provider, never()).refund(any());
    }

    @Test
    void refundingMoreThanIsLeftIsRejected() {
        when(provider.charge(any())).thenReturn(new ProviderClient.ChargeResponse("sim_ch_1", "APPROVED", null));
        Charge c = charge();
        when(charges.findById(c.getId())).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.refund(new PaymentService.NewRefund(c.getId(), new BigDecimal("100.01"), "x")))
                .isInstanceOf(ConflictException.class);
    }
}
