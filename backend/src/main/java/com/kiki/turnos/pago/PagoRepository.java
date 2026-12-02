package com.kiki.turnos.pago;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    Optional<Pago> findByReferencia(String referencia);
    boolean existsByMpPagoId(String mpPagoId);

    @Query("select p from Pago p where p.negocioId = :negocioId and p.turno.id in :turnos order by p.id")
    List<Pago> deTurnos(Long negocioId, Collection<Long> turnos);

    /** Con bloqueo de fila: el webhook repetido y la tarea de vencimiento no se pisan. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pago p where p.referencia = :referencia")
    Optional<Pago> bloquearPorReferencia(String referencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pago p where p.id = :id")
    Optional<Pago> bloquear(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Pago p where p.negocioId = :negocioId and p.turno.id = :turnoId
            and p.estado in (EstadoSenia.PENDIENTE, EstadoSenia.PAGADA)""")
    Optional<Pago> bloquearVigente(Long negocioId, Long turnoId);

    @Query("select p.id from Pago p where p.estado = EstadoSenia.PENDIENTE and p.venceEn < :ahora")
    List<Long> vencidos(OffsetDateTime ahora);

    @Query("""
            select p.id from Pago p where p.estado = EstadoSenia.DEVUELTA
            and p.medio = MedioPago.MERCADO_PAGO and p.devueltoEn is null""")
    List<Long> porDevolver();

    @Query("""
            select p from Pago p join fetch p.turno t join fetch t.cliente join fetch t.servicio
            left join fetch t.atendido
            where p.negocioId = :negocioId and p.estado = EstadoSenia.PENDIENTE
            and t.estado = EstadoTurno.PENDIENTE order by p.venceEn nulls last""")
    List<Pago> pendientes(Long negocioId);
}
