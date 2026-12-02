package com.kiki.turnos.turno;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TurnoRepository extends JpaRepository<Turno, Long> {
    String CON_TODO = """
            select t from Turno t join fetch t.profesional join fetch t.servicio
            join fetch t.cliente left join fetch t.atendido
            """;

    @Query(CON_TODO + " where t.id = :id and t.negocioId = :negocioId")
    Optional<Turno> buscar(Long id, Long negocioId);

    @Query(CON_TODO + " where t.tokenPublico = :token")
    Optional<Turno> buscarPorToken(String token);

    @Query(CON_TODO + """
             where t.negocioId = :negocioId and t.inicio < :hasta and t.fin > :desde
             order by t.inicio, t.id""")
    List<Turno> agenda(Long negocioId, OffsetDateTime desde, OffsetDateTime hasta);

    @Query("""
            select t from Turno t join fetch t.servicio
            where t.negocioId = :negocioId and t.profesional.id in :profesionales
            and t.inicio < :hasta and t.fin > :desde and t.estado in :estados""")
    List<Turno> ocupando(Long negocioId, Collection<Long> profesionales, OffsetDateTime desde, OffsetDateTime hasta,
                         Collection<EstadoTurno> estados);

    @Query(CON_TODO + " where t.negocioId = :negocioId and t.cliente.id = :clienteId order by t.inicio desc")
    List<Turno> delCliente(Long negocioId, Long clienteId, Pageable pagina);

    @Query("""
            select count(t) from Turno t where t.negocioId = :negocioId and t.cliente.id = :clienteId
            and t.inicio > :ahora and t.estado in :estados""")
    long contarFuturos(Long negocioId, Long clienteId, OffsetDateTime ahora, Collection<EstadoTurno> estados);
}
