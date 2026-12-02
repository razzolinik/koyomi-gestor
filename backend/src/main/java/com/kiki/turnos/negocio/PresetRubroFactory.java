package com.kiki.turnos.negocio;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.equipo.Servicio;
import com.kiki.turnos.equipo.ServicioRepository;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Factory: lee los archivos de presets y arma la configuración inicial según el rubro.
 * Sumar un rubro es sumar un archivo, sin tocar código ni base.
 */
@Component
public class PresetRubroFactory {
    private static final String OTRO = "otro";
    private final Map<String, PresetRubro> presets = new TreeMap<>();
    private final ServicioRepository servicios;

    public PresetRubroFactory(ObjectMapper json, ServicioRepository servicios) throws IOException {
        this.servicios = servicios;
        for (Resource r : new PathMatchingResourcePatternResolver().getResources("classpath:presets/*.json")) {
            try (var in = r.getInputStream()) {
                var p = json.readValue(in, PresetRubro.class);
                presets.put(p.rubro(), p);
            }
        }
    }

    /** Todos los rubros por nombre, con "otro" siempre al final. */
    public List<PresetRubro> todos() {
        return presets.values().stream()
                .sorted(Comparator.comparing((PresetRubro p) -> OTRO.equals(p.rubro())).thenComparing(PresetRubro::nombre))
                .toList();
    }

    public PresetRubro buscar(String rubro) {
        return Optional.ofNullable(presets.get(rubro)).orElseThrow(() -> ApiException.regla("Rubro desconocido"));
    }

    /** Copia vocabulario y campos al negocio. Después todo se puede editar. */
    public void configurar(Negocio n, String rubro) {
        var p = buscar(rubro);
        n.setRubro(p.rubro());
        n.setUsaAtendido(p.usaAtendido());
        n.setVocabulario(new HashMap<>(p.vocabulario()));
        n.setCampos(new ArrayList<>(p.campos()));
    }

    /** Precarga los servicios sugeridos. El negocio ya tiene que estar guardado. */
    public void precargarServicios(Negocio n) {
        for (var s : buscar(n.getRubro()).servicios()) {
            var servicio = new Servicio();
            servicio.setNegocioId(n.getId());
            servicio.setNombre(s.nombre());
            servicio.setDuracionMin(s.duracionMin());
            servicio.setMargenMin(s.margenMin());
            servicios.save(servicio);
        }
    }
}
