package travel.tripforge.payments.charge;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "charges")
public class Charge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private String bookingId;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChargeStatus status;

    @Column(name = "refunded_amount", nullable = false)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(name = "provider_ref")
    private String providerRef;

    @Column(name = "decline_code")
    private String declineCode;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Charge() {
    }

    public static Charge pending(String bookingId, String customerId, BigDecimal amount, String currency) {
        Charge c = new Charge();
        c.bookingId = bookingId;
        c.customerId = customerId;
        c.amount = amount;
        c.currency = currency;
        c.status = ChargeStatus.PENDING;
        return c;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void approved(String providerRef) {
        this.status = ChargeStatus.APPROVED;
        this.providerRef = providerRef;
    }

    public void declined(String providerRef, String declineCode) {
        this.status = ChargeStatus.DECLINED;
        this.providerRef = providerRef;
        this.declineCode = declineCode;
    }

    public void failed(String reason) {
        this.status = ChargeStatus.FAILED;
        this.failureReason = reason == null || reason.length() <= 255 ? reason : reason.substring(0, 255);
    }

    public boolean refundable() {
        return status == ChargeStatus.APPROVED || status == ChargeStatus.PARTIALLY_REFUNDED;
    }

    public BigDecimal remaining() {
        return amount.subtract(refundedAmount);
    }

    public void refunded(BigDecimal refund) {
        refundedAmount = refundedAmount.add(refund);
        status = refundedAmount.compareTo(amount) >= 0 ? ChargeStatus.REFUNDED : ChargeStatus.PARTIALLY_REFUNDED;
    }

    public UUID getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public ChargeStatus getStatus() {
        return status;
    }

    public BigDecimal getRefundedAmount() {
        return refundedAmount;
    }

    public String getProviderRef() {
        return providerRef;
    }

    public String getDeclineCode() {
        return declineCode;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
