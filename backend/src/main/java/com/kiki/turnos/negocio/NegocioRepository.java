package com.kiki.turnos.negocio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {
    Optional<Negocio> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
