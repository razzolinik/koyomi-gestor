package com.kiki.turnos.turno;

import com.kiki.turnos.pago.EstadoSenia;
import com.kiki.turnos.pago.MedioPago;
import com.kiki.turnos.pago.Pago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

public record TurnoResponse(
        Long id, OffsetDateTime inicio, OffsetDateTime fin, EstadoTurno estado, OffsetDateTime llegadaEn,
        Turno.Origen origen, String notas, Map<String, Object> campos,
        Ref profesional, Ref servicio, ClienteRef cliente, Ref atendido, Senia senia) {

    public record Ref(Long id, String nombre) {}
    public record ClienteRef(Long id, String nombre, String telefono) {}
    public record Senia(EstadoSenia estado, BigDecimal monto, MedioPago medio, OffsetDateTime venceEn) {}

    public static TurnoResponse de(Turno t, Pago p) {
        return new TurnoResponse(t.getId(), t.getInicio(), t.getFin(), t.getEstado(), t.getLlegadaEn(), t.getOrigen(),
                t.getNotas(), t.getCampos(),
                new Ref(t.getProfesional().getId(), t.getProfesional().getNombre()),
                new Ref(t.getServicio().getId(), t.getServicio().getNombre()),
                new ClienteRef(t.getCliente().getId(), t.getCliente().getNombre(), t.getCliente().getTelefono()),
                t.getAtendido() == null ? null : new Ref(t.getAtendido().getId(), t.getAtendido().getNombre()),
                p == null ? new Senia(EstadoSenia.NO_REQUIERE, null, null, null)
                        : new Senia(p.getEstado(), p.getMonto(), p.getMedio(), p.getVenceEn()));
    }
}
