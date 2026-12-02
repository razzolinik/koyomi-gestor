package com.kiki.turnos.notificacion;

import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.turno.Turno;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** WhatsApp Cloud API: fuera de una conversación abierta solo acepta plantillas aprobadas. */
@Component
class CanalWhatsapp implements CanalNotificacion {
    @Override
    public Negocio.Canal tipo() { return Negocio.Canal.WHATSAPP; }

    @Override
    public String destino(Turno t) { return t.getCliente().getTelefono().substring(1); }

    @Override
    public String mensaje(Negocio n, Turno t, String cuando) {
        return "Hola %s, te recordamos el turno de %s para %s en %s: %s. Respondé Confirmo o Cancelo."
                .formatted(t.getCliente().getNombre(), t.getServicio().getNombre(), t.aQuien(), n.getNombre(), cuando);
    }

    @Override
    public Map<String, Object> datos(Negocio n, Turno t, String cuando) {
        return Map.of("plantilla", "recordatorio_turno", "idioma", "es_AR", "parametros",
                List.of(t.getCliente().getNombre(), t.getServicio().getNombre(), t.aQuien(), n.getNombre(), cuando));
    }
}
