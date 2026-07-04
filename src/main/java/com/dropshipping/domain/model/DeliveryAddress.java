package com.dropshipping.domain.model;

import java.util.Objects;

public final class DeliveryAddress {

    private final String street;
    private final String city;
    private final String region;
    private final String postalCode;
    private final String country;

    public DeliveryAddress(String street, String city, String region, String postalCode, String country) {
        this.street = Objects.requireNonNull(street, "street is required");
        this.city = Objects.requireNonNull(city, "city is required");
        this.region = Objects.requireNonNull(region, "region is required");
        this.postalCode = Objects.requireNonNull(postalCode, "postalCode is required");
        this.country = Objects.requireNonNull(country, "country is required");
    }

    public String getStreet() { return street; }
    public String getCity() { return city; }
    public String getRegion() { return region; }
    public String getPostalCode() { return postalCode; }
    public String getCountry() { return country; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DeliveryAddress)) return false;
        DeliveryAddress that = (DeliveryAddress) o;
        return Objects.equals(street, that.street)
                && Objects.equals(city, that.city)
                && Objects.equals(region, that.region)
                && Objects.equals(postalCode, that.postalCode)
                && Objects.equals(country, that.country);
    }

    @Override
    public int hashCode() {
        return Objects.hash(street, city, region, postalCode, country);
    }

    @Override
    public String toString() {
        return street + ", " + city + ", " + region + " " + postalCode + ", " + country;
    }
}
