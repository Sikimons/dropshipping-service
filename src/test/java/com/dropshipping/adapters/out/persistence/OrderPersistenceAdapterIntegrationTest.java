package com.dropshipping.adapters.out.persistence;

import com.dropshipping.PostgresTestContainer;
import com.dropshipping.domain.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@Sql(scripts = {"/db/fixtures/order-test-fixture.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = "/db/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class OrderPersistenceAdapterIntegrationTest {

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @Autowired
    private OrderPersistenceAdapter adapter;

    private static final UUID PROVIDER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID PENDING_ORDER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Test
    void givenFixtureOrders_whenFindAllByProviderId_thenReturnsOrdersSortedByExpectedDispatchDate() {
        List<DropshippingOrder> orders = adapter.findAllByProviderId(PROVIDER_ID, null);

        assertFalse(orders.isEmpty());
        for (int i = 1; i < orders.size(); i++) {
            assertFalse(
                    orders.get(i).getExpectedDispatchDate()
                            .isBefore(orders.get(i - 1).getExpectedDispatchDate()),
                    "Orders should be sorted by expectedDispatchDate ascending"
            );
        }
    }

    @Test
    void givenDifferentProviderId_whenFindAllByProviderId_thenReturnsEmptyList() {
        UUID unknownProvider = UUID.fromString("99999999-9999-9999-9999-999999999999");
        List<DropshippingOrder> orders = adapter.findAllByProviderId(unknownProvider, null);
        assertTrue(orders.isEmpty());
    }

    @Test
    void givenExistingOrder_whenFindByIdAndProviderId_thenReturnsOrder() {
        Optional<DropshippingOrder> result = adapter.findByIdAndProviderId(PENDING_ORDER_ID, PROVIDER_ID);
        assertTrue(result.isPresent());
        assertEquals(OrderStatus.PENDING, result.get().getStatus());
    }

    @Test
    void givenWrongProviderId_whenFindByIdAndProviderId_thenReturnsEmpty() {
        Optional<DropshippingOrder> result = adapter.findByIdAndProviderId(
                PENDING_ORDER_ID, UUID.fromString("99999999-9999-9999-9999-999999999999"));
        assertTrue(result.isEmpty());
    }

    @Test
    void givenPendingOrder_whenSaveOrderAndAudit_thenOrderAndAuditArePersisted() {
        Optional<DropshippingOrder> optional = adapter.findByIdAndProviderId(PENDING_ORDER_ID, PROVIDER_ID);
        assertTrue(optional.isPresent());

        DropshippingOrder order = optional.get();
        OrderAuditEntry audit = order.accept(LocalDate.now().plusDays(5), PROVIDER_ID);

        DropshippingOrder saved = adapter.saveOrderAndAudit(order, audit);

        assertEquals(OrderStatus.ACCEPTED, saved.getStatus());
        assertNotNull(saved.getEstimatedDispatchDate());
    }
}
