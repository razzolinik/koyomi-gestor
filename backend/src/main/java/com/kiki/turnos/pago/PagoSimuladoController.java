package com.kiki.turnos.pago;

import com.kiki.turnos.comun.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/** Reemplaza a la pantalla de Mercado Pago en desarrollo y en la demo. */
@RestController
@RequestMapping("/api/publico/pagos/simulado/{referencia}")
@ConditionalOnProperty(name = "app.pagos.proveedor", havingValue = "simulado")
@RequiredArgsConstructor
class PagoSimuladoController {
    record Info(BigDecimal monto, EstadoSenia estado, String reserva) {}

    private final PagoRepository pagos;
    private final PasarelaSimulada pasarela;
    private final PagoService servicio;

    @GetMapping
    @Transactional(readOnly = true)
    Info ver(@PathVariable String referencia) {
        var p = pago(referencia);
        return new Info(p.getMonto(), p.getEstado(), p.getTurno().getTokenPublico());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void aprobar(@PathVariable String referencia) {
        servicio.procesarAviso(pasarela.aprobar(referencia, pago(referencia).getMonto()));
    }

    private Pago pago(String referencia) {
        return pagos.findByReferencia(referencia).orElseThrow(() -> ApiException.noEncontrado("El pago no existe"));
    }
}
