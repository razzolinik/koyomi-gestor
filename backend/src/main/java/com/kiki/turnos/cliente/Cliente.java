package com.kiki.turnos.cliente;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "cliente")
@Getter
@Setter
@NoArgsConstructor
public class Cliente extends EntidadNegocio {
    private String nombre;
    private String telefono;
    private String email;
    private boolean aceptaWhatsapp;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> campos = new HashMap<>();
    private String notas;
    private OffsetDateTime creadoEn;
}
