package com.kiki.turnos.panel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PanelUsuarioRepository extends JpaRepository<PanelUsuario, Long> {
    Optional<PanelUsuario> findByUsuarioIdAndNegocioId(Long usuarioId, Long negocioId);
}
