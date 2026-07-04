package com.dropshipping.adapters.in.rest.mapper;

import com.dropshipping.adapters.in.rest.model.CustomerContact;
import com.dropshipping.adapters.in.rest.model.DeliveryAddress;
import com.dropshipping.adapters.in.rest.model.ProviderOrderView;
import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderStatus;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public final class OrderApiMapper {

    private OrderApiMapper() {}

    public static ProviderOrderView toView(DropshippingOrder order) {
        ProviderOrderView view = new ProviderOrderView();
        view.setOrderId(order.getId());
        view.setProductCode(order.getProductCode());
        view.setProductDescription(order.getProductDescription());
        view.setQuantity(order.getQuantity());
        view.setDeliveryAddress(toAddressDto(order.getDeliveryAddress()));
        view.setCustomerContact(toContactDto(order.getCustomerContact()));
        view.setExpectedDispatchDate(order.getExpectedDispatchDate());
        view.setSpecialConditions(order.getSpecialConditions());
        view.setStatus(toApiStatus(order.getStatus()));
        view.setEstimatedDispatchDate(order.getEstimatedDispatchDate());
        view.setRejectionReason(order.getRejectionReason());
        view.setCreatedAt(OffsetDateTime.ofInstant(order.getCreatedAt(), ZoneOffset.UTC));
        view.setUpdatedAt(OffsetDateTime.ofInstant(order.getUpdatedAt(), ZoneOffset.UTC));
        return view;
    }

    private static DeliveryAddress toAddressDto(com.dropshipping.domain.model.DeliveryAddress addr) {
        DeliveryAddress dto = new DeliveryAddress();
        dto.setStreet(addr.getStreet());
        dto.setCity(addr.getCity());
        dto.setRegion(addr.getRegion());
        dto.setPostalCode(addr.getPostalCode());
        dto.setCountry(addr.getCountry());
        return dto;
    }

    private static CustomerContact toContactDto(com.dropshipping.domain.model.CustomerContact contact) {
        CustomerContact dto = new CustomerContact();
        dto.setName(contact.getName());
        dto.setPhone(contact.getPhone());
        dto.setEmail(contact.getEmail());
        return dto;
    }

    private static com.dropshipping.adapters.in.rest.model.OrderStatus toApiStatus(OrderStatus status) {
        return com.dropshipping.adapters.in.rest.model.OrderStatus.fromValue(status.name());
    }
}
