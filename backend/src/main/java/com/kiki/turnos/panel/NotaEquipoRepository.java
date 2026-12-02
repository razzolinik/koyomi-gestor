package com.kiki.turnos.panel;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NotaEquipoRepository extends JpaRepository<NotaEquipo, Long> {
    @Query("""
            select n, u.nombre from NotaEquipo n join Usuario u on u.id = n.usuarioId and u.negocioId = n.negocioId
            where n.negocioId = :negocioId order by n.id desc""")
    List<Object[]> ultimas(Long negocioId, Pageable pagina);

    Optional<NotaEquipo> findByIdAndNegocioId(Long id, Long negocioId);
}
