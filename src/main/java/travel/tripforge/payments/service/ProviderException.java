package travel.tripforge.payments.service;

/** The payment provider could not be reached or answered with an error. */
public class ProviderException extends RuntimeException {

    private final String chargeId;

    public ProviderException(String message, String chargeId, Throwable cause) {
        super(message, cause);
        this.chargeId = chargeId;
    }

    public String getChargeId() {
        return chargeId;
    }
}
