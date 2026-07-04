package com.dropshipping.adapters.out.persistence;

import com.dropshipping.domain.model.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "dropshipping_orders")
@Getter
@Setter
@NoArgsConstructor
public class OrderJpaEntity {

    @Id
    @Column(name = "id", columnDefinition = "uuid")
    private UUID id;

    @Column(name = "product_code", nullable = false)
    private String productCode;

    @Column(name = "product_description", nullable = false, columnDefinition = "text")
    private String productDescription;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Embedded
    private DeliveryAddressEmbeddable deliveryAddress;

    @Embedded
    private CustomerContactEmbeddable customerContact;

    @Column(name = "expected_dispatch_date", nullable = false)
    private LocalDate expectedDispatchDate;

    @Column(name = "special_conditions", columnDefinition = "text")
    private String specialConditions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    @Column(name = "assigned_provider_id", nullable = false, columnDefinition = "uuid")
    private UUID assignedProviderId;

    @Column(name = "estimated_dispatch_date")
    private LocalDate estimatedDispatchDate;

    @Column(name = "rejection_reason", columnDefinition = "text")
    private String rejectionReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
