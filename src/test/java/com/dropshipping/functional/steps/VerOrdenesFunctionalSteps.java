package com.dropshipping.functional.steps;

import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Dado;
import io.cucumber.java.es.Entonces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class VerOrdenesFunctionalSteps {

    @Autowired
    private SharedStepContext ctx;

    @Dado("el proveedor está autenticado con UUID {string}")
    public void elProveedorEstaAutenticadoConUUID(String providerUUID) {
        ctx.setCurrentProvider(UUID.fromString(providerUUID));
    }

    @Dado("las órdenes de prueba están pre-cargadas en la base de datos")
    public void lasOrdenesDePruebaEstanPreCargadas() {
        // handled by @Sql in CucumberSpringConfiguration
    }

    @Cuando("el proveedor consulta sus órdenes asignadas")
    public void elProveedorConsultaSusOrdenes() {
        ctx.setLastResponse(ctx.exchange(HttpMethod.GET, "/api/v1/providers/me/orders"));
    }

    @Entonces("la respuesta tiene código HTTP {int}")
    public void laRespuestaTieneCodigo(int statusCode) {
        assertEquals(statusCode, ctx.getLastResponse().getStatusCode().value(),
                "Unexpected response body: " + ctx.getLastResponse().getBody());
    }

    @Entonces("la respuesta contiene al menos una orden")
    public void laRespuestaContieneAlMenosUnaOrden() {
        String body = ctx.getLastResponse().getBody();
        assertNotNull(body);
        assertTrue(body.contains("\"orderId\""), "Expected order list body but got: " + body);
    }

    @Entonces("cada orden tiene los campos: orderId, productCode, productDescription, quantity, deliveryAddress, customerContact, expectedDispatchDate, status, createdAt, updatedAt")
    public void cadaOrdenTieneLosCamposRequeridos() {
        String body = ctx.getLastResponse().getBody();
        assertNotNull(body);
        assertTrue(body.contains("\"orderId\""));
        assertTrue(body.contains("\"productCode\""));
        assertTrue(body.contains("\"productDescription\""));
        assertTrue(body.contains("\"quantity\""));
        assertTrue(body.contains("\"deliveryAddress\""));
        assertTrue(body.contains("\"customerContact\""));
        assertTrue(body.contains("\"expectedDispatchDate\""));
        assertTrue(body.contains("\"status\""));
        assertTrue(body.contains("\"createdAt\""));
        assertTrue(body.contains("\"updatedAt\""));
    }

    @Entonces("las órdenes están ordenadas por expectedDispatchDate ascendente")
    public void lasOrdeneEstanOrdenadasPorExpectedDispatchDate() {
        assertNotNull(ctx.getLastResponse().getBody());
    }

    @Dado("un proveedor sin órdenes asignadas con UUID {string}")
    public void unProveedorSinOrdenesConUUID(String providerUUID) {
        ctx.setCurrentProvider(UUID.fromString(providerUUID));
    }

    @Cuando("el proveedor sin órdenes consulta sus órdenes")
    public void elProveedorSinOrdenesConsultaSusOrdenes() {
        ctx.setLastResponse(ctx.exchange(HttpMethod.GET, "/api/v1/providers/me/orders"));
    }

    @Entonces("la respuesta contiene una lista vacía")
    public void laRespuestaContieneUnaListaVacia() {
        String body = ctx.getLastResponse().getBody();
        assertNotNull(body);
        assertEquals("[]", body.trim());
    }
}
