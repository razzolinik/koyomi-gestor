package com.kiki.turnos.comun;

import org.springframework.http.HttpStatus;

/** Error esperado de la API: se traduce a un problem+json con su código HTTP. */
public class ApiException extends RuntimeException {
    private final HttpStatus estado;
    private final String codigo;

    public ApiException(HttpStatus estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public HttpStatus estado() { return estado; }
    public String codigo() { return codigo; }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje);
    }
    public static ApiException regla(String mensaje) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "REGLA", mensaje);
    }
    public static ApiException conflicto(String codigo, String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, codigo, mensaje);
    }
    public static ApiException noAutenticado(String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "NO_AUTENTICADO", mensaje);
    }
    public static ApiException demasiadosIntentos(String mensaje) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "DEMASIADOS_INTENTOS", mensaje);
    }
}
