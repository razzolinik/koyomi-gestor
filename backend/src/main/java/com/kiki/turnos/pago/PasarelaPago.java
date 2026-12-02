package com.kiki.turnos.pago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Strategy: de dónde sale el link de pago y cómo se consulta. */
public interface PasarelaPago {
    record PedidoLink(String referencia, String titulo, BigDecimal monto, OffsetDateTime vence, String urlVuelta) {}

    /** Lo que dice la API de la pasarela, nunca lo que dice el aviso. */
    record PagoExterno(String id, String referencia, boolean aprobado, BigDecimal monto, String moneda) {}

    String crearLink(PedidoLink pedido);
    PagoExterno consultar(String id);
    void devolver(String id);
}
