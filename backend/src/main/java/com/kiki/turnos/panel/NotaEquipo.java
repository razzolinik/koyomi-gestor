package com.kiki.turnos.panel;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "nota_equipo")
@Getter
@Setter
@NoArgsConstructor
public class NotaEquipo extends EntidadNegocio {
    private Long usuarioId;
    private String texto;
    private OffsetDateTime creadoEn;
}
