package com.kiki.turnos.equipo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Long> {
    Optional<Profesional> findByIdAndNegocioId(Long id, Long negocioId);
    List<Profesional> findByNegocioIdOrderById(Long negocioId);
    Optional<Profesional> findByUsuarioIdAndNegocioId(Long usuarioId, Long negocioId);
}
