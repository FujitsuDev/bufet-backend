package ru.fujitsu.cafeteria.payment;

public class PaymentGatewayException extends RuntimeException {

    public enum Outcome {
        DECLINED,
        UNKNOWN
    }

    private final Outcome outcome;

    /**
     * Use DECLINED only when the provider confirms that no money moved. Use UNKNOWN for
     * temporary failures and uncertain outcomes that must be retried with the same key.
     */
    public PaymentGatewayException(Outcome outcome, String message) {
        super(message);
        this.outcome = outcome;
    }

    public Outcome getOutcome() {
        return outcome;
    }
}
