-- El corazon del sistema: la base impide dos turnos en el mismo horario para el
-- mismo profesional, aunque dos personas reserven en el mismo instante.
-- '[)' deja pegar un turno a continuacion de otro (10:00-10:30 y 10:30-11:00).
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE turno ADD CONSTRAINT turno_sin_superposicion
    EXCLUDE USING gist (profesional_id WITH =, tstzrange(inicio, fin, '[)') WITH &&)
    WHERE (estado IN ('PENDIENTE', 'CONFIRMADO'));
