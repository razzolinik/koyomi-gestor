package com.kiki.turnos.cuenta;

import com.kiki.turnos.seguridad.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @Query("select u from Usuario u where lower(u.email) = lower(:email)")
    Optional<Usuario> buscarPorEmail(String email);

    Optional<Usuario> findByIdAndNegocioId(Long id, Long negocioId);
    List<Usuario> findByNegocioIdOrderByNombre(Long negocioId);
    Optional<Usuario> findByInvitacionHash(String hash);
    long countByNegocioIdAndRolAndActivoTrueAndPasswordHashNotNull(Long negocioId, Rol rol);
}
