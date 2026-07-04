package com.dropshipping.domain.model;

import com.dropshipping.domain.exception.InvalidDispatchDateException;
import com.dropshipping.domain.exception.InvalidOrderStateTransitionException;
import com.dropshipping.domain.exception.InvalidRejectionReasonException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class DropshippingOrder {

    private final UUID id;
    private final String productCode;
    private final String productDescription;
    private final int quantity;
    private final DeliveryAddress deliveryAddress;
    private final CustomerContact customerContact;
    private final LocalDate expectedDispatchDate;
    private final String specialConditions;
    private final UUID assignedProviderId;
    private final Instant createdAt;

    private OrderStatus status;
    private LocalDate estimatedDispatchDate;
    private String rejectionReason;
    private Instant updatedAt;

    public DropshippingOrder(UUID id, String productCode, String productDescription, int quantity,
                             DeliveryAddress deliveryAddress, CustomerContact customerContact,
                             LocalDate expectedDispatchDate, String specialConditions,
                             OrderStatus status, UUID assignedProviderId,
                             LocalDate estimatedDispatchDate, String rejectionReason,
                             Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id);
        this.productCode = Objects.requireNonNull(productCode);
        this.productDescription = Objects.requireNonNull(productDescription);
        this.quantity = quantity;
        this.deliveryAddress = Objects.requireNonNull(deliveryAddress);
        this.customerContact = Objects.requireNonNull(customerContact);
        this.expectedDispatchDate = Objects.requireNonNull(expectedDispatchDate);
        this.specialConditions = specialConditions;
        this.status = Objects.requireNonNull(status);
        this.assignedProviderId = Objects.requireNonNull(assignedProviderId);
        this.estimatedDispatchDate = estimatedDispatchDate;
        this.rejectionReason = rejectionReason;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public OrderAuditEntry accept(LocalDate estimatedDispatchDate, UUID actorId) {
        if (status != OrderStatus.PENDING) {
            throw new InvalidOrderStateTransitionException(id, status, "accept");
        }
        if (estimatedDispatchDate == null || estimatedDispatchDate.isBefore(LocalDate.now())) {
            throw new InvalidDispatchDateException(estimatedDispatchDate);
        }
        OrderStatus previous = this.status;
        this.status = OrderStatus.ACCEPTED;
        this.estimatedDispatchDate = estimatedDispatchDate;
        this.updatedAt = Instant.now();
        return new OrderAuditEntry(
                UUID.randomUUID(), id, previous, OrderStatus.ACCEPTED, actorId, "PROVIDER",
                this.updatedAt, Map.of("estimatedDispatchDate", estimatedDispatchDate.toString())
        );
    }

    public OrderAuditEntry reject(String rejectionReason, UUID actorId) {
        if (status != OrderStatus.PENDING) {
            throw new InvalidOrderStateTransitionException(id, status, "reject");
        }
        if (rejectionReason == null || rejectionReason.length() < 10 || rejectionReason.length() > 500) {
            throw new InvalidRejectionReasonException(rejectionReason);
        }
        OrderStatus previous = this.status;
        this.status = OrderStatus.REJECTED;
        this.rejectionReason = rejectionReason;
        this.updatedAt = Instant.now();
        return new OrderAuditEntry(
                UUID.randomUUID(), id, previous, OrderStatus.REJECTED, actorId, "PROVIDER",
                this.updatedAt, Map.of("rejectionReason", rejectionReason)
        );
    }

    public UUID getId() { return id; }
    public String getProductCode() { return productCode; }
    public String getProductDescription() { return productDescription; }
    public int getQuantity() { return quantity; }
    public DeliveryAddress getDeliveryAddress() { return deliveryAddress; }
    public CustomerContact getCustomerContact() { return customerContact; }
    public LocalDate getExpectedDispatchDate() { return expectedDispatchDate; }
    public String getSpecialConditions() { return specialConditions; }
    public OrderStatus getStatus() { return status; }
    public UUID getAssignedProviderId() { return assignedProviderId; }
    public LocalDate getEstimatedDispatchDate() { return estimatedDispatchDate; }
    public String getRejectionReason() { return rejectionReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DropshippingOrder)) return false;
        return Objects.equals(id, ((DropshippingOrder) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "DropshippingOrder{id=" + id + ", status=" + status + ", productCode=" + productCode + "}";
    }
}
