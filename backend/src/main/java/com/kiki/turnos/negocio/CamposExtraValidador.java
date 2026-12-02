package com.kiki.turnos.negocio;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.equipo.ProfesionalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Valida el JSONB de campos extra contra la definición del rubro: nada que no esté definido entra. */
@Component
@RequiredArgsConstructor
public class CamposExtraValidador {
    private final ProfesionalRepository profesionales;

    public Map<String, Object> validar(Negocio n, CampoDef.Destino destino, Map<String, Object> valores) {
        return validar(n, destino, valores, false);
    }

    /** @param soloPublicos para la reserva online: rechaza los campos que el negocio no publicó. */
    public Map<String, Object> validar(Negocio n, CampoDef.Destino destino, Map<String, Object> valores,
                                       boolean soloPublicos) {
        Map<String, Object> entrada = new HashMap<>(valores == null ? Map.of() : valores);
        Map<String, Object> limpio = new LinkedHashMap<>();
        for (var def : n.getCampos()) {
            if (def.destino() != destino || (soloPublicos && !def.publico())) continue;
            Object v = entrada.remove(def.clave());
            if (v == null || (v instanceof String s && s.isBlank())) {
                if (def.obligatorio()) throw ApiException.regla("Falta completar: " + def.etiqueta());
                continue;
            }
            limpio.put(def.clave(), convertir(n, def, v));
        }
        if (!entrada.isEmpty()) throw ApiException.regla("Hay campos que no corresponden a este rubro");
        return limpio;
    }

    private Object convertir(Negocio n, CampoDef def, Object v) {
        return switch (def.tipo()) {
            case TEXTO -> texto(def, v, 160);
            case TEXTO_LARGO -> texto(def, v, 1000);
            case NUMERO -> {
                if (!(v instanceof Number num) || !Double.isFinite(num.doubleValue())
                        || Math.abs(num.doubleValue()) > 1_000_000) throw invalido(def);
                yield num;
            }
            case FECHA -> {
                try {
                    yield LocalDate.parse(texto(def, v, 10)).toString();
                } catch (DateTimeParseException e) {
                    throw invalido(def);
                }
            }
            case OPCION -> {
                String s = texto(def, v, 60);
                if (def.opciones() == null || !def.opciones().contains(s)) throw invalido(def);
                yield s;
            }
            case PROFESIONAL -> {
                if (!(v instanceof Number num)
                        || profesionales.findByIdAndNegocioId(num.longValue(), n.getId()).isEmpty()) throw invalido(def);
                yield num.longValue();
            }
        };
    }

    private static String texto(CampoDef def, Object v, int max) {
        if (!(v instanceof String s) || s.length() > max) throw invalido(def);
        return s.strip();
    }

    private static ApiException invalido(CampoDef def) {
        return ApiException.regla("Valor inválido en " + def.etiqueta());
    }
}
