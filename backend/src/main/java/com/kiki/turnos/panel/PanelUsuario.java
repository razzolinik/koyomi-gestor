package com.kiki.turnos.panel;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "panel_usuario")
@Getter
@Setter
@NoArgsConstructor
public class PanelUsuario extends EntidadNegocio {
    private Long usuarioId;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Pieza> disposicion = new ArrayList<>();
}
