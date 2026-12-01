package travel.tripforge.payments.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.payments.charge.Charge;
import travel.tripforge.payments.service.ConflictException;
import travel.tripforge.payments.service.PaymentService;
import travel.tripforge.payments.service.ProviderException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentsController.class)
class PaymentsControllerTest {

    private static final String CHARGE = """
            {"bookingId":"b-1","customerId":"cust-1","amount":120.50,"currency":"GBP","cardToken":"tok_visa"}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    PaymentService service;

    @Test
    void chargeIs201WithItsStatus() throws Exception {
        Charge c = Charge.pending("b-1", "cust-1", new BigDecimal("120.50"), "GBP");
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.declined("sim_ch_1", "insufficient_funds");
        when(service.charge(any())).thenReturn(c);

        mvc.perform(post("/charges").contentType(MediaType.APPLICATION_JSON).content(CHARGE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.declineCode").value("insufficient_funds"));
    }

    @Test
    void providerFailureIs502() throws Exception {
        when(service.charge(any())).thenThrow(new ProviderException("payment provider error", "ch-1", null));

        mvc.perform(post("/charges").contentType(MediaType.APPLICATION_JSON).content(CHARGE))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.chargeId").value("ch-1"));
    }

    @Test
    void invalidChargeIs400() throws Exception {
        mvc.perform(post("/charges").contentType(MediaType.APPLICATION_JSON).content("{\"amount\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refundOfADeclinedChargeIs409() throws Exception {
        when(service.refund(any())).thenThrow(new ConflictException("cannot be refunded"));

        mvc.perform(post("/refunds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chargeId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isConflict());
    }
}
