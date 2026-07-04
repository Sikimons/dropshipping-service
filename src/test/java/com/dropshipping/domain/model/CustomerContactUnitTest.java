package com.dropshipping.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomerContactUnitTest {

    @Test
    void givenValidInputs_whenCreated_thenFieldsMatchConstructorArgs() {
        CustomerContact contact = new CustomerContact("Juan Pérez", "+56912345678", "juan@test.com");
        assertEquals("Juan Pérez", contact.getName());
        assertEquals("+56912345678", contact.getPhone());
        assertEquals("juan@test.com", contact.getEmail());
    }

    @Test
    void givenNullEmail_whenCreated_thenEmailIsNull() {
        CustomerContact contact = new CustomerContact("Ana", "+1", null);
        assertNull(contact.getEmail());
    }

    @Test
    void givenTwoContactsWithSameValues_whenCompared_thenAreEqual() {
        CustomerContact a = new CustomerContact("A", "+1", "a@a.com");
        CustomerContact b = new CustomerContact("A", "+1", "a@a.com");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void givenNullName_whenCreated_thenThrowsNullPointerException() {
        assertThrows(NullPointerException.class,
                () -> new CustomerContact(null, "+1", null));
    }
}
