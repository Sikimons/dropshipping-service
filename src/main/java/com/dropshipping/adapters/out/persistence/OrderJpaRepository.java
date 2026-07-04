package com.dropshipping.adapters.out.persistence;

import com.dropshipping.domain.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, UUID> {

    Optional<OrderJpaEntity> findByIdAndAssignedProviderId(UUID id, UUID assignedProviderId);

    List<OrderJpaEntity> findAllByAssignedProviderIdOrderByExpectedDispatchDateAsc(UUID assignedProviderId);

    List<OrderJpaEntity> findAllByAssignedProviderIdAndStatusOrderByExpectedDispatchDateAsc(
            UUID assignedProviderId, OrderStatus status);
}
