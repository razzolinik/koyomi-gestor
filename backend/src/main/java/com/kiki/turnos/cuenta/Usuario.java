package com.kiki.turnos.cuenta;

import com.kiki.turnos.comun.EntidadNegocio;
import com.kiki.turnos.seguridad.Rol;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario extends EntidadNegocio {
    private String nombre;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Rol rol;
    private boolean activo = true;
    private int intentosFallidos;
    private OffsetDateTime bloqueadoHasta;
    private String invitacionHash;
    private OffsetDateTime invitacionVence;
    private int versionSesion;
    private OffsetDateTime creadoEn;
}
