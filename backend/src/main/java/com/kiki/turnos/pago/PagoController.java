package com.kiki.turnos.pago;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/publico/pagos")
@RequiredArgsConstructor
public class PagoController {
    private final FirmaWebhook firma;
    private final PagoService pagos;

    @PostMapping("/webhook")
    ResponseEntity<Void> webhook(
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String requestId,
            @RequestParam(value = "data.id", required = false) String dataId,
            @RequestParam(required = false) String type) {
        if (!firma.valida(xSignature, requestId, dataId)) return ResponseEntity.status(401).build();
        if ("payment".equals(type)) pagos.procesarAviso(dataId);
        return ResponseEntity.ok().build();
    }
}
