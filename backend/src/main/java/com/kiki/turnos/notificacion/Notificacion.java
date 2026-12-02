package com.kiki.turnos.notificacion;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

/** Fila del outbox. La escribe la API en la misma transacción que el turno; la envía n8n. */
@Entity
@Table(name = "notificacion")
@Getter
@Setter
@NoArgsConstructor
public class Notificacion extends EntidadNegocio {
    public enum Tipo { RECORDATORIO_24H, RECORDATORIO_2H, CALENDARIO_CREAR, CALENDARIO_MOVER, CALENDARIO_BORRAR }
    public enum Canal { WHATSAPP, TELEGRAM, GOOGLE_CALENDAR }
    public enum Estado { PENDIENTE, ENVIADO, ERROR, CANCELADO }
    public enum Respuesta { CONFIRMO, CANCELO }

    private Long turnoId;
    @Enumerated(EnumType.STRING)
    private Tipo tipo;
    @Enumerated(EnumType.STRING)
    private Canal canal;
    private String destino;
    private String mensaje;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> datos = new HashMap<>();
    private OffsetDateTime enviarEn;
    @Enumerated(EnumType.STRING)
    private Estado estado = Estado.PENDIENTE;
    private int intentos;
    private String error;
    private OffsetDateTime enviadoEn;
    @Enumerated(EnumType.STRING)
    private Respuesta respuesta;
    private OffsetDateTime respuestaProcesadaEn;
    private OffsetDateTime creadoEn;
}
