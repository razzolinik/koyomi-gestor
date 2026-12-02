package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;

/** Franja semanal. Sin profesional es el horario del local. */
@Entity
@Table(name = "horario")
@Getter
@Setter
@NoArgsConstructor
public class Horario extends EntidadNegocio {
    private Long profesionalId;
    private int diaSemana;
    // Hora de pared: no se convierte de zona al guardar.
    @JdbcTypeCode(SqlTypes.LOCAL_TIME)
    private LocalTime desde;
    @JdbcTypeCode(SqlTypes.LOCAL_TIME)
    private LocalTime hasta;
}
