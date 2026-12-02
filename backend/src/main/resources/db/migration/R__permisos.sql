-- Permisos minimos para los dos usuarios de base. Es repetible: si se agrega una
-- tabla, sumarla a este archivo lo vuelve a correr.
-- v1
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_turnos') THEN
        GRANT USAGE ON SCHEMA public TO app_turnos;
        GRANT SELECT, INSERT, UPDATE, DELETE ON
            negocio, usuario, profesional, servicio, profesional_servicio, horario, bloqueo,
            cliente, atendido, turno, pago, lista_espera, notificacion, panel_usuario, nota_equipo
            TO app_turnos;
        -- Auditoria: solo inserciones (y lectura). Ni la API puede reescribirla.
        GRANT SELECT, INSERT ON auditoria TO app_turnos;
        GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO app_turnos;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'n8n_notif') THEN
        GRANT USAGE ON SCHEMA public TO n8n_notif;
        GRANT SELECT ON notificacion TO n8n_notif;
        GRANT UPDATE (estado, intentos, error, enviado_en, respuesta, datos) ON notificacion TO n8n_notif;
    END IF;
END $$;
