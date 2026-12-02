package com.kiki.turnos.cliente;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByIdAndNegocioId(Long id, Long negocioId);
    Optional<Cliente> findByNegocioIdAndTelefono(Long negocioId, String telefono);

    /** Por nombre, teléfono o nombre de la mascota. Los patrones llegan armados y escapados. */
    @Query("""
            select c from Cliente c where c.negocioId = :negocioId and (
                lower(c.nombre) like :patron escape '!'
                or (:digitos is not null and c.telefono like :digitos)
                or exists (select 1 from Atendido a where a.negocioId = c.negocioId and a.cliente = c
                           and a.activo = true and lower(a.nombre) like :patron escape '!'))
            order by c.nombre""")
    List<Cliente> buscar(Long negocioId, String patron, String digitos, Pageable pagina);

    List<Cliente> findByNegocioIdOrderByNombre(Long negocioId, Pageable pagina);
}
