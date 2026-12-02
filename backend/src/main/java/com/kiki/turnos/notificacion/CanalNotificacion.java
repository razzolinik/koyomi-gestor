package com.kiki.turnos.notificacion;

import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.turno.Turno;

import java.util.Map;

/** Strategy: a dónde va y qué dice un recordatorio según el canal. */
public interface CanalNotificacion {
    Negocio.Canal tipo();
    String destino(Turno t);
    String mensaje(Negocio n, Turno t, String cuando);
    /** Parámetros que n8n le pasa a la plantilla. */
    Map<String, Object> datos(Negocio n, Turno t, String cuando);
}
