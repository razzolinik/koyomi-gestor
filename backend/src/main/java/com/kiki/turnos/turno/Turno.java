package com.kiki.turnos.turno;

import com.kiki.turnos.cliente.Atendido;
import com.kiki.turnos.cliente.Cliente;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.EntidadNegocio;
import com.kiki.turnos.equipo.Profesional;
import com.kiki.turnos.equipo.Servicio;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "turno")
@Getter
@Setter
@NoArgsConstructor
public class Turno extends EntidadNegocio {
    public enum Origen { RECEPCION, PUBLICO }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profesional_id")
    private Profesional profesional;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atendido_id")
    private Atendido atendido;

    private OffsetDateTime inicio;
    private OffsetDateTime fin;
    /** Sin setter: solo cambia por las transiciones de EstadoTurno. */
    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    private EstadoTurno estado = EstadoTurno.PENDIENTE;
    private OffsetDateTime llegadaEn;
    private OffsetDateTime canceladoEn;
    @Enumerated(EnumType.STRING)
    private Origen origen;
    private String notas;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> campos = new HashMap<>();
    private String tokenPublico;
    @Version
    private long version;
    private OffsetDateTime creadoEn;

    public void confirmar() { estado = estado.confirmar(); }
    public void atender() { estado = estado.atender(); }
    public void marcarAusente() { estado = estado.marcarAusente(); }

    public void cancelar(OffsetDateTime ahora) {
        estado = estado.cancelar();
        canceladoEn = ahora;
    }

    public void llego(OffsetDateTime ahora) {
        exigirVigente("marcar la llegada de");
        llegadaEn = ahora;
    }

    /** Reprogramar cambia el horario, no el estado. */
    public void reprogramar(OffsetDateTime nuevoInicio, Duration duracion, Profesional p) {
        exigirVigente("reprogramar");
        inicio = nuevoInicio;
        fin = nuevoInicio.plus(duracion);
        profesional = p;
        llegadaEn = null;
    }

    public void exigirVigente(String accion) {
        if (!estado.ocupaHorario()) {
            throw ApiException.conflicto("TRANSICION_INVALIDA",
                    "No se puede %s un turno %s".formatted(accion, estado.name().toLowerCase()));
        }
    }

    /** Nombre de quien se atiende: la mascota si hay, si no el cliente. */
    public String aQuien() { return atendido != null ? atendido.getNombre() : cliente.getNombre(); }
}
