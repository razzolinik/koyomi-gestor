package com.kiki.turnos.espera;

import com.kiki.turnos.cliente.Cliente;
import com.kiki.turnos.comun.EntidadNegocio;
import com.kiki.turnos.equipo.Servicio;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lista_espera")
@Getter
@Setter
@NoArgsConstructor
public class ListaEspera extends EntidadNegocio {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;
    private Long profesionalId;
    /** 1 = lunes ... 7 = domingo. Vacío = cualquier día. */
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Integer> dias = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.LOCAL_TIME)
    private LocalTime desde;
    @JdbcTypeCode(SqlTypes.LOCAL_TIME)
    private LocalTime hasta;
    private LocalDate validaHasta;
    private String notas;
    private boolean activa = true;
    private OffsetDateTime creadoEn;
}
