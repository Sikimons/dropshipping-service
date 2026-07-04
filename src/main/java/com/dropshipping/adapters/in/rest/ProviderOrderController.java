package com.dropshipping.adapters.in.rest;

import com.dropshipping.adapters.in.rest.api.ApiApi;
import com.dropshipping.adapters.in.rest.mapper.OrderApiMapper;
import com.dropshipping.adapters.in.rest.model.AcceptOrderRequest;
import com.dropshipping.adapters.in.rest.model.OrderStatus;
import com.dropshipping.adapters.in.rest.model.ProviderOrderView;
import com.dropshipping.adapters.in.rest.model.RejectOrderRequest;
import com.dropshipping.application.port.in.AcceptOrderPort;
import com.dropshipping.application.port.in.GetProviderOrdersPort;
import com.dropshipping.application.port.in.RejectOrderPort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
public class ProviderOrderController implements ApiApi {

    private final GetProviderOrdersPort getOrdersPort;
    private final AcceptOrderPort acceptOrderPort;
    private final RejectOrderPort rejectOrderPort;

    public ProviderOrderController(GetProviderOrdersPort getOrdersPort,
                                   AcceptOrderPort acceptOrderPort,
                                   RejectOrderPort rejectOrderPort) {
        this.getOrdersPort = getOrdersPort;
        this.acceptOrderPort = acceptOrderPort;
        this.rejectOrderPort = rejectOrderPort;
    }

    @Override
    public ResponseEntity<List<ProviderOrderView>> getMyOrders(OrderStatus status) {
        UUID providerId = extractProviderId();
        com.dropshipping.domain.model.OrderStatus domainStatus = status != null
                ? com.dropshipping.domain.model.OrderStatus.valueOf(status.getValue())
                : null;

        List<ProviderOrderView> views = getOrdersPort.getOrders(providerId, domainStatus)
                .stream().map(OrderApiMapper::toView).collect(Collectors.toList());

        return ResponseEntity.ok(views);
    }

    @Override
    public ResponseEntity<ProviderOrderView> acceptOrder(UUID orderId, AcceptOrderRequest body) {
        UUID providerId = extractProviderId();
        return ResponseEntity.ok(
                OrderApiMapper.toView(acceptOrderPort.accept(orderId, providerId, body.getEstimatedDispatchDate()))
        );
    }

    @Override
    public ResponseEntity<ProviderOrderView> rejectOrder(UUID orderId, RejectOrderRequest body) {
        UUID providerId = extractProviderId();
        return ResponseEntity.ok(
                OrderApiMapper.toView(rejectOrderPort.reject(orderId, providerId, body.getRejectionReason()))
        );
    }

    private UUID extractProviderId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return UUID.fromString(auth.getName());
    }
}
