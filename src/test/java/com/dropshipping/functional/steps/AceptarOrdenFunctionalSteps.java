package com.dropshipping.functional.steps;

import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Entonces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class AceptarOrdenFunctionalSteps {

    @Autowired
    private SharedStepContext ctx;

    @Cuando("el proveedor acepta la orden {string} con fecha estimada {string}")
    public void elProveedorAceptaLaOrdenConFechaEstimada(String orderId, String date) {
        String body = "{\"estimatedDispatchDate\":\"" + date + "\"}";
        ctx.setLastResponse(ctx.exchange(HttpMethod.POST, "/api/v1/providers/me/orders/" + orderId + "/accept", body));
    }

    @Cuando("el proveedor acepta la orden {string} sin fecha estimada")
    public void elProveedorAceptaLaOrdenSinFechaEstimada(String orderId) {
        ctx.setLastResponse(ctx.exchange(HttpMethod.POST, "/api/v1/providers/me/orders/" + orderId + "/accept", "{}"));
    }

    @Entonces("el estado de la orden en la respuesta es {string}")
    public void elEstadoDeLaOrdenEnLaRespuestaEs(String expectedStatus) {
        String body = ctx.getLastResponse().getBody();
        assertTrue(body != null && body.contains("\"status\":\"" + expectedStatus + "\""),
                "Expected status " + expectedStatus + " in body: " + body);
    }

    @Entonces("la fecha estimada en la respuesta es {string}")
    public void laFechaEstimadaEnLaRespuestaEs(String expectedDate) {
        String body = ctx.getLastResponse().getBody();
        assertTrue(body != null && body.contains("\"estimatedDispatchDate\":\"" + expectedDate + "\""),
                "Expected date " + expectedDate + " in body: " + body);
    }

    @Entonces("el código de error en la respuesta es {string}")
    public void elCodigoDeErrorEnLaRespuestaEs(String expectedCode) {
        String body = ctx.getLastResponse().getBody();
        assertTrue(body != null && body.contains("\"code\":\"" + expectedCode + "\""),
                "Expected error code " + expectedCode + " in body: " + body);
    }
}
