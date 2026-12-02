package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.time.OffsetDateTime;

/** Vacaciones, feriados y cierres. Sin profesional cierra todo el local. */
@Entity
@Table(name = "bloqueo")
@Getter
@Setter
@NoArgsConstructor
public class Bloqueo extends EntidadNegocio {
    private Long profesionalId;
    private OffsetDateTime inicio;
    private OffsetDateTime fin;
    private String motivo;
}
