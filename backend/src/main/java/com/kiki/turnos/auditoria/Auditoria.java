package com.kiki.turnos.auditoria;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Immutable
@Table(name = "auditoria")
@Getter
@Setter
@NoArgsConstructor
public class Auditoria extends EntidadNegocio {
    private Long usuarioId;
    private String entidad;
    private Long entidadId;
    private String accion;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> detalle = Map.of();
    private OffsetDateTime creadoEn;
}
