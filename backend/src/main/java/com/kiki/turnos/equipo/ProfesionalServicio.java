package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "profesional_servicio")
@Getter
@Setter
@NoArgsConstructor
public class ProfesionalServicio extends EntidadNegocio {
    private Long profesionalId;
    private Long servicioId;
}
