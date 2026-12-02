package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "profesional")
@Getter
@Setter
@NoArgsConstructor
public class Profesional extends EntidadNegocio {
    private String nombre;
    private String color = "#4E6B57";
    private Long usuarioId;
    private boolean activo = true;
}
