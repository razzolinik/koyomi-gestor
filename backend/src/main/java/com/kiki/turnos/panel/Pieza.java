package com.kiki.turnos.panel;

import jakarta.validation.constraints.*;

/** Un widget ubicado en la grilla de 12 columnas. */
public record Pieza(
        @NotBlank @Pattern(regexp = "^[a-z-]{2,40}$") String id,
        @Min(0) @Max(11) int x, @Min(0) @Max(500) int y, @Min(1) @Max(12) int w, @Min(1) @Max(40) int h) {}
