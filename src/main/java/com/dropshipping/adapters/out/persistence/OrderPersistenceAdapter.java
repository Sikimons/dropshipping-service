package com.dropshipping.adapters.out.persistence;

import com.dropshipping.application.port.out.OrderAuditRepositoryPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.model.*;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class OrderPersistenceAdapter implements OrderRepositoryPort, OrderAuditRepositoryPort {

    private final OrderJpaRepository orderRepo;
    private final OrderAuditJpaRepository auditRepo;
    private final ObjectMapper objectMapper;

    public OrderPersistenceAdapter(OrderJpaRepository orderRepo,
                                   OrderAuditJpaRepository auditRepo,
                                   ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.auditRepo = auditRepo;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<DropshippingOrder> findByIdAndProviderId(UUID orderId, UUID providerId) {
        return orderRepo.findByIdAndAssignedProviderId(orderId, providerId)
                .map(this::toDomain);
    }

    @Override
    public List<DropshippingOrder> findAllByProviderId(UUID providerId, OrderStatus statusFilter) {
        if (statusFilter == null) {
            return orderRepo.findAllByAssignedProviderIdOrderByExpectedDispatchDateAsc(providerId)
                    .stream().map(this::toDomain).collect(Collectors.toList());
        }
        return orderRepo.findAllByAssignedProviderIdAndStatusOrderByExpectedDispatchDateAsc(providerId, statusFilter)
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DropshippingOrder saveOrderAndAudit(DropshippingOrder order, OrderAuditEntry audit) {
        OrderJpaEntity entity = orderRepo.findById(order.getId())
                .orElseGet(() -> toJpa(order));

        entity.setStatus(order.getStatus());
        entity.setEstimatedDispatchDate(order.getEstimatedDispatchDate());
        entity.setRejectionReason(order.getRejectionReason());
        entity.setUpdatedAt(Instant.now());

        OrderJpaEntity saved = orderRepo.save(entity);
        auditRepo.save(toAuditJpa(audit));

        return toDomain(saved);
    }

    @Override
    public void save(OrderAuditEntry auditEntry) {
        auditRepo.save(toAuditJpa(auditEntry));
    }

    private DropshippingOrder toDomain(OrderJpaEntity e) {
        DeliveryAddressEmbeddable da = e.getDeliveryAddress();
        CustomerContactEmbeddable cc = e.getCustomerContact();
        return new DropshippingOrder(
                e.getId(), e.getProductCode(), e.getProductDescription(), e.getQuantity(),
                new DeliveryAddress(da.getStreet(), da.getCity(), da.getRegion(), da.getPostalCode(), da.getCountry()),
                new CustomerContact(cc.getName(), cc.getPhone(), cc.getEmail()),
                e.getExpectedDispatchDate(), e.getSpecialConditions(),
                e.getStatus(), e.getAssignedProviderId(),
                e.getEstimatedDispatchDate(), e.getRejectionReason(),
                e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private OrderJpaEntity toJpa(DropshippingOrder order) {
        OrderJpaEntity entity = new OrderJpaEntity();
        entity.setId(order.getId());
        entity.setProductCode(order.getProductCode());
        entity.setProductDescription(order.getProductDescription());
        entity.setQuantity(order.getQuantity());

        DeliveryAddressEmbeddable da = new DeliveryAddressEmbeddable();
        da.setStreet(order.getDeliveryAddress().getStreet());
        da.setCity(order.getDeliveryAddress().getCity());
        da.setRegion(order.getDeliveryAddress().getRegion());
        da.setPostalCode(order.getDeliveryAddress().getPostalCode());
        da.setCountry(order.getDeliveryAddress().getCountry());
        entity.setDeliveryAddress(da);

        CustomerContactEmbeddable cc = new CustomerContactEmbeddable();
        cc.setName(order.getCustomerContact().getName());
        cc.setPhone(order.getCustomerContact().getPhone());
        cc.setEmail(order.getCustomerContact().getEmail());
        entity.setCustomerContact(cc);

        entity.setExpectedDispatchDate(order.getExpectedDispatchDate());
        entity.setSpecialConditions(order.getSpecialConditions());
        entity.setStatus(order.getStatus());
        entity.setAssignedProviderId(order.getAssignedProviderId());
        entity.setEstimatedDispatchDate(order.getEstimatedDispatchDate());
        entity.setRejectionReason(order.getRejectionReason());
        entity.setCreatedAt(order.getCreatedAt());
        entity.setUpdatedAt(order.getUpdatedAt());
        return entity;
    }

    private OrderAuditJpaEntity toAuditJpa(OrderAuditEntry audit) {
        OrderAuditJpaEntity entity = new OrderAuditJpaEntity();
        entity.setId(audit.getId());
        entity.setOrderId(audit.getOrderId());
        entity.setPreviousStatus(audit.getPreviousStatus());
        entity.setNewStatus(audit.getNewStatus());
        entity.setActorId(audit.getActorId());
        entity.setActorType(audit.getActorType());
        entity.setTimestamp(audit.getTimestamp());
        entity.setMetadata(toJsonString(audit.getMetadata()));
        return entity;
    }

    private String toJsonString(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception e) {
            return "{}";
        }
    }
}
