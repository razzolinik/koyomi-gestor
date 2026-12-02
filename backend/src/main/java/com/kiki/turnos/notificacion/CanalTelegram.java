package com.kiki.turnos.notificacion;

import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.turno.Turno;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Plan B gratis. El chat de destino lo resuelve n8n (en la demo, uno fijo). */
@Component
class CanalTelegram implements CanalNotificacion {
    @Override
    public Negocio.Canal tipo() { return Negocio.Canal.TELEGRAM; }

    @Override
    public String destino(Turno t) { return t.getCliente().getTelefono(); }

    @Override
    public String mensaje(Negocio n, Turno t, String cuando) {
        return "Recordatorio de %s\n%s, tenés turno de %s para %s: %s."
                .formatted(n.getNombre(), t.getCliente().getNombre(), t.getServicio().getNombre(), t.aQuien(), cuando);
    }

    @Override
    public Map<String, Object> datos(Negocio n, Turno t, String cuando) { return Map.of(); }
}
