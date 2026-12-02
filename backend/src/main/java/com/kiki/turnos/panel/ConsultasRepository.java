package com.kiki.turnos.panel;

import com.kiki.turnos.turno.Turno;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Consultas de solo lectura para widgets y reportes. Todas filtran por negocio. */
public interface ConsultasRepository extends Repository<Turno, Long> {

    interface MinutosPorDia {
        Long getProfesionalId();
        LocalDate getDia();
        Long getMinutos();
    }

    interface Conteo {
        String getEstado();
        Long getCantidad();
    }

    interface VacunaPorVencer {
        Long getAtendidoId();
        Long getClienteId();
        String getAtendido();
        String getCliente();
        String getTelefono();
        LocalDate getFecha();
    }

    interface ClienteAusente {
        Long getClienteId();
        String getCliente();
        String getTelefono();
        LocalDate getUltima();
    }

    interface PorServicio {
        String getServicio();
        Long getCantidad();
    }

    @Query(value = """
            SELECT t.profesional_id AS profesionalId, (t.inicio AT TIME ZONE :zona)::date AS dia,
                   (SUM(EXTRACT(EPOCH FROM t.fin - t.inicio)) / 60)::bigint AS minutos
            FROM turno t
            WHERE t.negocio_id = :negocioId AND t.inicio >= :desde AND t.inicio < :hasta
              AND t.estado IN ('PENDIENTE', 'CONFIRMADO', 'ATENDIDO')
            GROUP BY 1, 2""", nativeQuery = true)
    List<MinutosPorDia> minutosOcupados(Long negocioId, OffsetDateTime desde, OffsetDateTime hasta, String zona);

    /** Las señas vencidas no cuentan como cancelación: nunca llegaron a ser un turno firme. */
    @Query(value = """
            SELECT t.estado AS estado, COUNT(*) AS cantidad FROM turno t
            WHERE t.negocio_id = :negocioId AND t.inicio >= :desde AND t.inicio < :hasta
              AND NOT (t.estado = 'CANCELADO' AND EXISTS (
                  SELECT 1 FROM auditoria a WHERE a.negocio_id = t.negocio_id AND a.entidad = 'turno'
                  AND a.entidad_id = t.id AND a.accion = 'CANCELAR' AND a.detalle ->> 'motivo' = 'SENIA_VENCIDA'))
            GROUP BY t.estado""", nativeQuery = true)
    List<Conteo> porEstado(Long negocioId, OffsetDateTime desde, OffsetDateTime hasta);

    @Query(value = """
            SELECT s.nombre AS servicio, COUNT(*) AS cantidad
            FROM turno t JOIN servicio s ON s.id = t.servicio_id AND s.negocio_id = t.negocio_id
            WHERE t.negocio_id = :negocioId AND t.inicio >= :desde AND t.inicio < :hasta AND t.estado <> 'CANCELADO'
            GROUP BY s.nombre ORDER BY 2 DESC LIMIT 8""", nativeQuery = true)
    List<PorServicio> porServicio(Long negocioId, OffsetDateTime desde, OffsetDateTime hasta);

    @Query(value = """
            SELECT a.id AS atendidoId, c.id AS clienteId, a.nombre AS atendido, c.nombre AS cliente,
                   c.telefono AS telefono, (a.campos ->> 'proximaVacuna')::date AS fecha
            FROM atendido a JOIN cliente c ON c.id = a.cliente_id AND c.negocio_id = a.negocio_id
            WHERE a.negocio_id = :negocioId AND a.activo
              AND a.campos ->> 'proximaVacuna' ~ '^\\d{4}-\\d{2}-\\d{2}$'
              AND a.campos ->> 'proximaVacuna' <= :hasta
            ORDER BY 6 LIMIT 20""", nativeQuery = true)
    List<VacunaPorVencer> vacunasPorVencer(Long negocioId, String hasta);

    @Query(value = """
            SELECT c.id AS clienteId, c.nombre AS cliente, c.telefono AS telefono,
                   (MAX(t.inicio) AT TIME ZONE :zona)::date AS ultima
            FROM cliente c JOIN turno t ON t.cliente_id = c.id AND t.negocio_id = c.negocio_id
            WHERE c.negocio_id = :negocioId AND t.estado IN ('ATENDIDO', 'PENDIENTE', 'CONFIRMADO')
            GROUP BY c.id HAVING MAX(t.inicio) < :antesDe
            ORDER BY MAX(t.inicio) DESC LIMIT 20""", nativeQuery = true)
    List<ClienteAusente> clientesQueNoVuelven(Long negocioId, OffsetDateTime antesDe, String zona);
}
