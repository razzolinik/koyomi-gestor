package com.kiki.turnos.negocio;

import jakarta.validation.constraints.*;

import java.util.List;

/** Definición de un campo extra del rubro. Los valores viven en una columna JSONB. */
public record CampoDef(
        @NotBlank @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9]{0,39}$", message = "Solo letras y números") String clave,
        @NotBlank @Size(max = 60) String etiqueta,
        @NotNull Tipo tipo,
        @NotNull Destino destino,
        @Size(max = 30) List<@NotBlank @Size(max = 60) String> opciones,
        boolean obligatorio,
        boolean publico) {

    public enum Tipo { TEXTO, TEXTO_LARGO, NUMERO, FECHA, OPCION, PROFESIONAL }
    public enum Destino { CLIENTE, ATENDIDO, TURNO }
}
