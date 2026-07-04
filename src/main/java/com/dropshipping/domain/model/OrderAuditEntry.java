package com.dropshipping.domain.model;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class OrderAuditEntry {

    private final UUID id;
    private final UUID orderId;
    private final OrderStatus previousStatus;
    private final OrderStatus newStatus;
    private final UUID actorId;
    private final String actorType;
    private final Instant timestamp;
    private final Map<String, String> metadata;

    public OrderAuditEntry(UUID id, UUID orderId, OrderStatus previousStatus, OrderStatus newStatus,
                           UUID actorId, String actorType, Instant timestamp, Map<String, String> metadata) {
        this.id = Objects.requireNonNull(id);
        this.orderId = Objects.requireNonNull(orderId);
        this.previousStatus = previousStatus;
        this.newStatus = Objects.requireNonNull(newStatus);
        this.actorId = Objects.requireNonNull(actorId);
        this.actorType = Objects.requireNonNull(actorType);
        this.timestamp = Objects.requireNonNull(timestamp);
        this.metadata = metadata != null ? Collections.unmodifiableMap(metadata) : Collections.emptyMap();
    }

    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public OrderStatus getNewStatus() { return newStatus; }
    public UUID getActorId() { return actorId; }
    public String getActorType() { return actorType; }
    public Instant getTimestamp() { return timestamp; }
    public Map<String, String> getMetadata() { return metadata; }
}
