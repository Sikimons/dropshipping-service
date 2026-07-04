package com.dropshipping.application.port.out;

import com.dropshipping.domain.model.OrderAuditEntry;

public interface OrderAuditRepositoryPort {

    void save(OrderAuditEntry auditEntry);
}
