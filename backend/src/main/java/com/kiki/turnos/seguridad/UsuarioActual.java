package com.kiki.turnos.seguridad;

/** Quién está logueado. Se arma desde la base en cada request, no desde el token. */
public record UsuarioActual(Long id, Long negocioId, Rol rol, String nombre, String email) {}
