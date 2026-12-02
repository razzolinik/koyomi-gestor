package com.kiki.turnos.cliente;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;

/** Mascota u otra persona a cargo del cliente. */
@Entity
@Table(name = "atendido")
@Getter
@Setter
@NoArgsConstructor
public class Atendido extends EntidadNegocio {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
    private String nombre;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> campos = new HashMap<>();
    private boolean activo = true;
}
