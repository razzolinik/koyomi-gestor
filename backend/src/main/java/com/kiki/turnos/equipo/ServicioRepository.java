package com.kiki.turnos.equipo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {
    Optional<Servicio> findByIdAndNegocioId(Long id, Long negocioId);
    List<Servicio> findByNegocioIdOrderById(Long negocioId);
}
