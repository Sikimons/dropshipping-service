package com.dropshipping.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeliveryAddressUnitTest {

    @Test
    void givenValidInputs_whenCreated_thenFieldsMatchConstructorArgs() {
        DeliveryAddress addr = new DeliveryAddress("Street 1", "City", "Region", "12345", "CL");
        assertEquals("Street 1", addr.getStreet());
        assertEquals("City", addr.getCity());
        assertEquals("Region", addr.getRegion());
        assertEquals("12345", addr.getPostalCode());
        assertEquals("CL", addr.getCountry());
    }

    @Test
    void givenTwoAddressesWithSameValues_whenCompared_thenAreEqual() {
        DeliveryAddress a = new DeliveryAddress("S", "C", "R", "P", "AR");
        DeliveryAddress b = new DeliveryAddress("S", "C", "R", "P", "AR");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void givenAddressesWithDifferentValues_whenCompared_thenAreNotEqual() {
        DeliveryAddress a = new DeliveryAddress("S1", "C", "R", "P", "AR");
        DeliveryAddress b = new DeliveryAddress("S2", "C", "R", "P", "AR");
        assertNotEquals(a, b);
    }

    @Test
    void givenNullStreet_whenCreated_thenThrowsNullPointerException() {
        assertThrows(NullPointerException.class,
                () -> new DeliveryAddress(null, "City", "Region", "00000", "CL"));
    }
}
