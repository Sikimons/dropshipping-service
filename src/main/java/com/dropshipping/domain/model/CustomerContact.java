package com.dropshipping.domain.model;

import java.util.Objects;

public final class CustomerContact {

    private final String name;
    private final String phone;
    private final String email;

    public CustomerContact(String name, String phone, String email) {
        this.name = Objects.requireNonNull(name, "name is required");
        this.phone = Objects.requireNonNull(phone, "phone is required");
        this.email = email;
    }

    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomerContact)) return false;
        CustomerContact that = (CustomerContact) o;
        return Objects.equals(name, that.name)
                && Objects.equals(phone, that.phone)
                && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, phone, email);
    }

    @Override
    public String toString() {
        return name + " (" + phone + ")";
    }
}
