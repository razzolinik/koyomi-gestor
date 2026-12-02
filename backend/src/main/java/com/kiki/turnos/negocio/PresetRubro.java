package com.kiki.turnos.negocio;

import java.util.List;
import java.util.Map;

/** Contenido de un archivo presets/*.json. */
public record PresetRubro(
        String rubro, String nombre, String descripcion, boolean usaAtendido,
        Map<String, String> vocabulario, List<CampoDef> campos, List<ServicioSugerido> servicios) {

    public record ServicioSugerido(String nombre, int duracionMin, int margenMin) {}
}
