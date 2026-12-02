package com.kiki.turnos.pago;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.AppPropiedades;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Habla con la pasarela. Las llamadas HTTP van siempre fuera de la transacción, para no
 * tener una conexión a la base esperando a un tercero.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PagoService {
    private final PagoRepository pagos;
    private final TurnoRepository turnos;
    private final SeniaService senias;
    private final CicloTurnoService ciclo;
    private final PasarelaPago pasarela;
    private final AppPropiedades app;
    private final TransactionTemplate tx;
    private final Clock reloj;

    /** Link para pagar la seña de una reserva. Si ya existía se reutiliza. */
    public String linkDePago(String tokenTurno) {
        record Datos(Long pagoId, String link, PasarelaPago.PedidoLink pedido) {}
        var d = tx.execute(s -> {
            var t = turnos.buscarPorToken(tokenTurno)
                    .orElseThrow(() -> ApiException.noEncontrado("La reserva no existe"));
            var p = pagos.deTurnos(t.getNegocioId(), List.of(t.getId())).stream()
                    .filter(x -> x.getEstado() == EstadoSenia.PENDIENTE).findFirst()
                    .filter(x -> t.getEstado() == EstadoTurno.PENDIENTE)
                    .orElseThrow(() -> ApiException.regla("Esta reserva no tiene una seña pendiente"));
            return new Datos(p.getId(), p.getLinkPago(), new PasarelaPago.PedidoLink(p.getReferencia(),
                    "Seña: " + t.getServicio().getNombre(), p.getMonto(), p.getVenceEn(),
                    app.frontUrl() + "/reserva/" + tokenTurno));
        });
        if (d.link() != null) return d.link();
        String link = pasarela.crearLink(d.pedido());
        tx.executeWithoutResult(s -> pagos.findById(d.pagoId()).ifPresent(p -> p.setLinkPago(link)));
        return link;
    }

    /** El aviso solo dice "mirá el pago X": la verdad se le pregunta a la API. */
    public void procesarAviso(String idExterno) {
        var externo = pasarela.consultar(idExterno);
        if (externo == null || !externo.aprobado() || externo.referencia() == null) return;
        tx.executeWithoutResult(s -> acreditar(externo));
    }

    private void acreditar(PasarelaPago.PagoExterno externo) {
        var p = pagos.bloquearPorReferencia(externo.referencia()).orElse(null);
        if (p == null) {
            log.warn("Aviso de un pago que no es de este sistema: {}", externo.id());
            return;
        }
        // Cada pago se procesa una sola vez aunque el aviso llegue repetido.
        if (pagos.existsByMpPagoId(externo.id())) return;
        var t = p.getTurno();
        if (!"ARS".equals(externo.moneda()) || externo.monto().compareTo(p.getMonto()) < 0) {
            log.warn("El pago {} no coincide con la seña {}: no se confirma", externo.id(), p.getId());
            return;
        }
        if (p.getEstado() != EstadoSenia.PENDIENTE || !t.getEstado().ocupaHorario()) {
            senias.registrarParaDevolver(t, externo.monto(), externo.id());
            return;
        }
        p.setEstado(EstadoSenia.PAGADA);
        p.setMedio(MedioPago.MERCADO_PAGO);
        p.setMpPagoId(externo.id());
        p.setVenceEn(null);
        p.setPagadoEn(OffsetDateTime.now(reloj));
        if (t.getEstado() == EstadoTurno.PENDIENTE) ciclo.confirmar(t, true);
    }

    public void vencerSenias() {
        for (Long id : pagos.vencidos(OffsetDateTime.now(reloj))) {
            seguro("vencer seña " + id, () -> tx.executeWithoutResult(s -> {
                var p = pagos.bloquear(id).orElseThrow();
                if (p.getEstado() != EstadoSenia.PENDIENTE || p.getVenceEn() == null
                        || p.getVenceEn().isAfter(OffsetDateTime.now(reloj))) return;
                if (p.getTurno().getEstado() == EstadoTurno.PENDIENTE) {
                    ciclo.cancelar(p.getTurno(), MotivoCancelacion.SENIA_VENCIDA);
                } else {
                    p.setEstado(EstadoSenia.NO_REQUIERE);
                }
            }));
        }
    }

    public void ejecutarDevoluciones() {
        for (Long id : pagos.porDevolver()) {
            seguro("devolver pago " + id, () -> {
                var p = pagos.findById(id).orElseThrow();
                pasarela.devolver(p.getMpPagoId()); // lleva clave de idempotencia: repetirla no devuelve dos veces
                tx.executeWithoutResult(s -> pagos.bloquear(id)
                        .ifPresent(x -> x.setDevueltoEn(OffsetDateTime.now(reloj))));
            });
        }
    }

    private static void seguro(String que, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            log.error("No se pudo {}", que, e);
        }
    }
}
