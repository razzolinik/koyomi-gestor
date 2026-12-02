package com.kiki.turnos.cliente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AtendidoRepository extends JpaRepository<Atendido, Long> {
    Optional<Atendido> findByIdAndNegocioId(Long id, Long negocioId);
    List<Atendido> findByNegocioIdAndClienteIdInAndActivoTrueOrderByNombre(Long negocioId, Collection<Long> clientes);
    Optional<Atendido> findFirstByNegocioIdAndClienteIdAndNombreIgnoreCaseAndActivoTrue(
            Long negocioId, Long clienteId, String nombre);
}
