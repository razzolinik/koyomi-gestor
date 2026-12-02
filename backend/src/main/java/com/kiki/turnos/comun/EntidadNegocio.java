package com.kiki.turnos.comun;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Base de toda entidad que pertenece a un negocio. */
@Getter
@Setter
@MappedSuperclass
public abstract class EntidadNegocio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private Long negocioId;
}
