package com.dropshipping.adapters.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class DeliveryAddressEmbeddable {

    @Column(name = "delivery_street", nullable = false)
    private String street;

    @Column(name = "delivery_city", nullable = false)
    private String city;

    @Column(name = "delivery_region", nullable = false)
    private String region;

    @Column(name = "delivery_postal_code", nullable = false)
    private String postalCode;

    @Column(name = "delivery_country", nullable = false)
    private String country;
}
