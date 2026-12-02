package com.kiki.turnos.equipo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProfesionalServicioRepository extends JpaRepository<ProfesionalServicio, Long> {
    List<ProfesionalServicio> findByNegocioId(Long negocioId);
    boolean existsByNegocioIdAndProfesionalIdAndServicioId(Long negocioId, Long profesionalId, Long servicioId);

    @Modifying
    @Query("delete from ProfesionalServicio p where p.negocioId = :negocioId and p.profesionalId = :profesionalId")
    void borrarDe(Long negocioId, Long profesionalId);
}
