package com.kiki.turnos.pago;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.negocio.NegocioRepository;
import com.kiki.turnos.turno.MotivoCancelacion;
import com.kiki.turnos.turno.Turno;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

/** Reglas de la seña. Siempre dentro de la transacción de quien lo llama. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class SeniaService {
    private final PagoRepository pagos;
    private final NegocioRepository negocios;
    private final Clock reloj;

    public Pago crearPendiente(Turno t, BigDecimal monto, OffsetDateTime vence) {
        var p = nuevo(t, monto);
        p.setVenceEn(vence);
        return pagos.save(p);
    }

    public void cobrarManual(Turno t, MedioPago medio) {
        var p = pagos.bloquearVigente(t.getNegocioId(), t.getId()).orElseGet(() -> {
            if (t.getServicio().montoSenia().signum() == 0) throw ApiException.regla("Este servicio no pide seña");
            return nuevo(t, t.getServicio().montoSenia());
        });
        if (p.getEstado() == EstadoSenia.PAGADA) throw ApiException.conflicto("SENIA_PAGADA", "La seña ya está paga");
        p.setEstado(EstadoSenia.PAGADA);
        p.setMedio(medio);
        p.setVenceEn(null);
        p.setPagadoEn(OffsetDateTime.now(reloj));
        pagos.save(p);
    }

    public void anularPendiente(Turno t) {
        pagos.bloquearVigente(t.getNegocioId(), t.getId())
                .filter(p -> p.getEstado() == EstadoSenia.PENDIENTE)
                .ifPresent(p -> p.setEstado(EstadoSenia.NO_REQUIERE));
    }

    /**
     * Si cancela el negocio se devuelve siempre. Si cancela el cliente decide la política:
     * con la anticipación pedida se devuelve, con menos se pierde.
     */
    public void resolverPorCancelacion(Turno t, MotivoCancelacion motivo, OffsetDateTime ahora) {
        pagos.bloquearVigente(t.getNegocioId(), t.getId()).ifPresent(p -> {
            if (p.getEstado() == EstadoSenia.PENDIENTE) {
                p.setEstado(EstadoSenia.NO_REQUIERE);
                return;
            }
            int horas = negocios.findById(t.getNegocioId()).orElseThrow().getSeniaHorasDevolucion();
            boolean aTiempo = !Duration.between(ahora, t.getInicio()).minusHours(horas).isNegative();
            boolean devolver = motivo == MotivoCancelacion.NEGOCIO || aTiempo;
            p.setEstado(devolver ? EstadoSenia.DEVUELTA : EstadoSenia.PERDIDA);
            // Lo pagado por Mercado Pago lo devuelve la tarea programada; lo manual, recepción en el momento.
            if (devolver && p.getMedio() != MedioPago.MERCADO_PAGO) p.setDevueltoEn(ahora);
        });
    }

    public void marcarPerdida(Turno t) {
        pagos.bloquearVigente(t.getNegocioId(), t.getId()).ifPresent(p -> p.setEstado(
                p.getEstado() == EstadoSenia.PAGADA ? EstadoSenia.PERDIDA : EstadoSenia.NO_REQUIERE));
    }

    /** Un pago que llegó tarde o repetido: queda registrado y la tarea programada lo devuelve. */
    public void registrarParaDevolver(Turno t, BigDecimal monto, String mpPagoId) {
        var p = nuevo(t, monto);
        p.setEstado(EstadoSenia.DEVUELTA);
        p.setMedio(MedioPago.MERCADO_PAGO);
        p.setMpPagoId(mpPagoId);
        p.setPagadoEn(OffsetDateTime.now(reloj));
        pagos.save(p);
    }

    private Pago nuevo(Turno t, BigDecimal monto) {
        var p = new Pago();
        p.setNegocioId(t.getNegocioId());
        p.setTurno(t);
        p.setMonto(monto);
        p.setReferencia(Tokens.nuevo());
        p.setCreadoEn(OffsetDateTime.now(reloj));
        return p;
    }
}
