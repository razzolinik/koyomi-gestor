package com.kiki.turnos.equipo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface HorarioRepository extends JpaRepository<Horario, Long> {
    List<Horario> findByNegocioIdOrderByDiaSemanaAscDesdeAsc(Long negocioId);

    @Modifying
    @Query("delete from Horario h where h.negocioId = :negocioId and h.profesionalId = :profesionalId")
    void borrarDeProfesional(Long negocioId, Long profesionalId);

    @Modifying
    @Query("delete from Horario h where h.negocioId = :negocioId and h.profesionalId is null")
    void borrarDelLocal(Long negocioId);
}
