package com.kiki.turnos.equipo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface BloqueoRepository extends JpaRepository<Bloqueo, Long> {
    Optional<Bloqueo> findByIdAndNegocioId(Long id, Long negocioId);

    @Query("""
            select b from Bloqueo b where b.negocioId = :negocioId
            and b.inicio < :hasta and b.fin > :desde order by b.inicio""")
    List<Bloqueo> enRango(Long negocioId, OffsetDateTime desde, OffsetDateTime hasta);
}
