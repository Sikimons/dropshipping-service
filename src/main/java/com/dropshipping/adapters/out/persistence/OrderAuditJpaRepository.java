package com.dropshipping.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderAuditJpaRepository extends JpaRepository<OrderAuditJpaEntity, UUID> {
}
