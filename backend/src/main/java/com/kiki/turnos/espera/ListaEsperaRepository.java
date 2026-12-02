package com.kiki.turnos.espera;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ListaEsperaRepository extends JpaRepository<ListaEspera, Long> {
    @Query("""
            select e from ListaEspera e join fetch e.cliente join fetch e.servicio
            where e.negocioId = :negocioId and e.activa = true
            and (e.validaHasta is null or e.validaHasta >= :hoy) order by e.creadoEn""")
    List<ListaEspera> activas(Long negocioId, LocalDate hoy);

    Optional<ListaEspera> findByIdAndNegocioId(Long id, Long negocioId);
}
