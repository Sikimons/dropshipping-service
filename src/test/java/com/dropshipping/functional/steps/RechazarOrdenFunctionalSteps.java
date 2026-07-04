package com.dropshipping.functional.steps;

import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Entonces;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class RechazarOrdenFunctionalSteps {

    @Autowired
    private SharedStepContext ctx;

    @Cuando("el proveedor rechaza la orden {string} con motivo {string}")
    public void elProveedorRechazaLaOrdenConMotivo(String orderId, String reason) {
        String escapedReason = reason.replace("\"", "\\\"");
        String body = "{\"rejectionReason\":\"" + escapedReason + "\"}";
        ctx.setLastResponse(ctx.exchange(HttpMethod.POST, "/api/v1/providers/me/orders/" + orderId + "/reject", body));
    }

    @Entonces("el motivo de rechazo en la respuesta es {string}")
    public void elMotivoDeRechazoEnLaRespuestaEs(String expectedReason) {
        String body = ctx.getLastResponse().getBody();
        assertTrue(body != null && body.contains("\"rejectionReason\":\"" + expectedReason + "\""),
                "Expected rejectionReason in body: " + body);
    }
}
