-- Todas las tablas, salvo negocio, llevan negocio_id. Las claves foraneas son
-- compuestas (negocio_id, id): la base misma impide mezclar datos de dos negocios.

CREATE TABLE negocio (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre                   VARCHAR(120) NOT NULL,
    rubro                    VARCHAR(40)  NOT NULL,
    telefono                 VARCHAR(16),
    zona_horaria             VARCHAR(60)  NOT NULL,
    slug                     VARCHAR(60)  NOT NULL UNIQUE,
    vocabulario              JSONB        NOT NULL DEFAULT '{}',
    campos                   JSONB        NOT NULL DEFAULT '[]',
    usa_atendido             BOOLEAN      NOT NULL DEFAULT FALSE,
    acento                   VARCHAR(20)  NOT NULL DEFAULT 'TERRACOTA',
    reserva_online           BOOLEAN      NOT NULL DEFAULT FALSE,
    politica_disponibilidad  VARCHAR(20)  NOT NULL DEFAULT 'DURACION',
    intervalo_min            INTEGER      NOT NULL DEFAULT 30 CHECK (intervalo_min BETWEEN 5 AND 240),
    anticipacion_min_horas   INTEGER      NOT NULL DEFAULT 2  CHECK (anticipacion_min_horas BETWEEN 0 AND 720),
    anticipacion_max_dias    INTEGER      NOT NULL DEFAULT 60 CHECK (anticipacion_max_dias BETWEEN 1 AND 365),
    recordatorios_activos    BOOLEAN      NOT NULL DEFAULT FALSE,
    recordatorio_24h         BOOLEAN      NOT NULL DEFAULT TRUE,
    recordatorio_2h          BOOLEAN      NOT NULL DEFAULT FALSE,
    canal                    VARCHAR(20)  NOT NULL DEFAULT 'WHATSAPP',
    google_calendar          BOOLEAN      NOT NULL DEFAULT FALSE,
    senia_vence_min          INTEGER      NOT NULL DEFAULT 30 CHECK (senia_vence_min BETWEEN 5 AND 1440),
    senia_horas_devolucion   INTEGER      NOT NULL DEFAULT 24 CHECK (senia_horas_devolucion BETWEEN 0 AND 720),
    configurado              BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en                TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE usuario (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id        BIGINT       NOT NULL REFERENCES negocio (id),
    nombre            VARCHAR(120) NOT NULL,
    email             VARCHAR(160) NOT NULL,
    password_hash     VARCHAR(100),
    rol               VARCHAR(20)  NOT NULL CHECK (rol IN ('ADMIN', 'RECEPCION', 'PROFESIONAL')),
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos INTEGER      NOT NULL DEFAULT 0,
    bloqueado_hasta   TIMESTAMPTZ,
    invitacion_hash   VARCHAR(64) UNIQUE,
    invitacion_vence  TIMESTAMPTZ,
    version_sesion    INTEGER      NOT NULL DEFAULT 0,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id)
);
CREATE UNIQUE INDEX usuario_email_unico ON usuario (lower(email));

CREATE TABLE profesional (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id BIGINT       NOT NULL REFERENCES negocio (id),
    nombre     VARCHAR(120) NOT NULL,
    color      VARCHAR(7)   NOT NULL DEFAULT '#4E6B57',
    usuario_id BIGINT,
    activo     BOOLEAN      NOT NULL DEFAULT TRUE,
    UNIQUE (negocio_id, id),
    UNIQUE (usuario_id),
    FOREIGN KEY (negocio_id, usuario_id) REFERENCES usuario (negocio_id, id)
);

CREATE TABLE servicio (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id        BIGINT       NOT NULL REFERENCES negocio (id),
    nombre            VARCHAR(120) NOT NULL,
    duracion_min      INTEGER      NOT NULL CHECK (duracion_min BETWEEN 5 AND 720),
    margen_min        INTEGER      NOT NULL DEFAULT 0 CHECK (margen_min BETWEEN 0 AND 240),
    precio            NUMERIC(12, 2) CHECK (precio >= 0),
    pide_senia        BOOLEAN      NOT NULL DEFAULT FALSE,
    senia_tipo        VARCHAR(20)  CHECK (senia_tipo IN ('FIJO', 'PORCENTAJE')),
    senia_valor       NUMERIC(12, 2) CHECK (senia_valor > 0),
    reservable_online BOOLEAN      NOT NULL DEFAULT TRUE,
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    UNIQUE (negocio_id, id),
    CHECK (NOT pide_senia OR (senia_tipo IS NOT NULL AND senia_valor IS NOT NULL)),
    CHECK (senia_tipo IS DISTINCT FROM 'PORCENTAJE' OR NOT pide_senia OR (precio IS NOT NULL AND senia_valor <= 100))
);

CREATE TABLE profesional_servicio (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT NOT NULL,
    profesional_id BIGINT NOT NULL,
    servicio_id    BIGINT NOT NULL,
    UNIQUE (profesional_id, servicio_id),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES profesional (negocio_id, id),
    FOREIGN KEY (negocio_id, servicio_id) REFERENCES servicio (negocio_id, id)
);

-- profesional_id NULL = horario del local
CREATE TABLE horario (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT   NOT NULL REFERENCES negocio (id),
    profesional_id BIGINT,
    dia_semana     INTEGER  NOT NULL CHECK (dia_semana BETWEEN 1 AND 7),
    desde          TIME     NOT NULL,
    hasta          TIME     NOT NULL,
    CHECK (desde < hasta),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES profesional (negocio_id, id)
);
CREATE INDEX horario_negocio_idx ON horario (negocio_id, profesional_id, dia_semana);

-- profesional_id NULL = cierra todo el local
CREATE TABLE bloqueo (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT      NOT NULL REFERENCES negocio (id),
    profesional_id BIGINT,
    inicio         TIMESTAMPTZ NOT NULL,
    fin            TIMESTAMPTZ NOT NULL,
    motivo         VARCHAR(160),
    CHECK (inicio < fin),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES profesional (negocio_id, id)
);
CREATE INDEX bloqueo_negocio_idx ON bloqueo (negocio_id, inicio, fin);

CREATE TABLE cliente (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id      BIGINT       NOT NULL REFERENCES negocio (id),
    nombre          VARCHAR(120) NOT NULL,
    telefono        VARCHAR(16)  NOT NULL CHECK (telefono ~ '^\+[1-9][0-9]{7,14}$'),
    email           VARCHAR(160),
    acepta_whatsapp BOOLEAN      NOT NULL DEFAULT FALSE,
    campos          JSONB        NOT NULL DEFAULT '{}',
    notas           VARCHAR(2000),
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id),
    UNIQUE (negocio_id, telefono)
);
CREATE INDEX cliente_nombre_idx ON cliente (negocio_id, lower(nombre));

CREATE TABLE atendido (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id BIGINT       NOT NULL,
    cliente_id BIGINT       NOT NULL,
    nombre     VARCHAR(120) NOT NULL,
    campos     JSONB        NOT NULL DEFAULT '{}',
    activo     BOOLEAN      NOT NULL DEFAULT TRUE,
    UNIQUE (negocio_id, id),
    FOREIGN KEY (negocio_id, cliente_id) REFERENCES cliente (negocio_id, id)
);
CREATE INDEX atendido_cliente_idx ON atendido (negocio_id, cliente_id);

CREATE TABLE turno (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT      NOT NULL REFERENCES negocio (id),
    profesional_id BIGINT      NOT NULL,
    servicio_id    BIGINT      NOT NULL,
    cliente_id     BIGINT      NOT NULL,
    atendido_id    BIGINT,
    inicio         TIMESTAMPTZ NOT NULL,
    fin            TIMESTAMPTZ NOT NULL,
    estado         VARCHAR(20) NOT NULL
        CHECK (estado IN ('PENDIENTE', 'CONFIRMADO', 'ATENDIDO', 'AUSENTE', 'CANCELADO')),
    llegada_en     TIMESTAMPTZ,
    cancelado_en   TIMESTAMPTZ,
    origen         VARCHAR(20) NOT NULL CHECK (origen IN ('RECEPCION', 'PUBLICO')),
    notas          VARCHAR(2000),
    campos         JSONB       NOT NULL DEFAULT '{}',
    token_publico  VARCHAR(64) NOT NULL UNIQUE,
    version        BIGINT      NOT NULL DEFAULT 0,
    creado_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (negocio_id, id),
    CHECK (inicio < fin),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES profesional (negocio_id, id),
    FOREIGN KEY (negocio_id, servicio_id) REFERENCES servicio (negocio_id, id),
    FOREIGN KEY (negocio_id, cliente_id) REFERENCES cliente (negocio_id, id),
    FOREIGN KEY (negocio_id, atendido_id) REFERENCES atendido (negocio_id, id)
);
CREATE INDEX turno_agenda_idx ON turno (negocio_id, inicio);
CREATE INDEX turno_cliente_idx ON turno (negocio_id, cliente_id, inicio);

CREATE TABLE pago (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT         NOT NULL,
    turno_id       BIGINT         NOT NULL,
    monto          NUMERIC(12, 2) NOT NULL CHECK (monto > 0),
    estado         VARCHAR(20)    NOT NULL
        CHECK (estado IN ('NO_REQUIERE', 'PENDIENTE', 'PAGADA', 'DEVUELTA', 'PERDIDA')),
    medio          VARCHAR(20)    CHECK (medio IN ('MERCADO_PAGO', 'EFECTIVO', 'TRANSFERENCIA')),
    referencia     VARCHAR(64)    NOT NULL UNIQUE,
    link_pago      VARCHAR(1000),
    mp_pago_id     VARCHAR(40) UNIQUE,
    vence_en       TIMESTAMPTZ,
    pagado_en      TIMESTAMPTZ,
    devuelto_en    TIMESTAMPTZ,
    creado_en      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    FOREIGN KEY (negocio_id, turno_id) REFERENCES turno (negocio_id, id)
);
CREATE INDEX pago_turno_idx ON pago (negocio_id, turno_id);
-- Un solo intento vivo por turno
CREATE UNIQUE INDEX pago_vigente_unico ON pago (turno_id) WHERE estado IN ('PENDIENTE', 'PAGADA');

CREATE TABLE lista_espera (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id     BIGINT      NOT NULL,
    cliente_id     BIGINT      NOT NULL,
    servicio_id    BIGINT      NOT NULL,
    profesional_id BIGINT,
    dias           JSONB       NOT NULL DEFAULT '[]',
    desde          TIME,
    hasta          TIME,
    valida_hasta   DATE,
    notas          VARCHAR(500),
    activa         BOOLEAN     NOT NULL DEFAULT TRUE,
    creado_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (negocio_id, cliente_id) REFERENCES cliente (negocio_id, id),
    FOREIGN KEY (negocio_id, servicio_id) REFERENCES servicio (negocio_id, id),
    FOREIGN KEY (negocio_id, profesional_id) REFERENCES profesional (negocio_id, id)
);

-- Outbox: la API escribe, n8n lee y marca. Es autosuficiente a proposito,
-- para que el usuario n8n_notif no necesite ver ninguna otra tabla.
CREATE TABLE notificacion (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id             BIGINT       NOT NULL,
    turno_id               BIGINT       NOT NULL,
    tipo                   VARCHAR(30)  NOT NULL
        CHECK (tipo IN ('RECORDATORIO_24H', 'RECORDATORIO_2H', 'CALENDARIO_CREAR', 'CALENDARIO_MOVER', 'CALENDARIO_BORRAR')),
    canal                  VARCHAR(20)  NOT NULL CHECK (canal IN ('WHATSAPP', 'TELEGRAM', 'GOOGLE_CALENDAR')),
    destino                VARCHAR(160),
    mensaje                VARCHAR(1000),
    datos                  JSONB        NOT NULL DEFAULT '{}',
    enviar_en              TIMESTAMPTZ  NOT NULL,
    estado                 VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE'
        CHECK (estado IN ('PENDIENTE', 'ENVIADO', 'ERROR', 'CANCELADO')),
    intentos               INTEGER      NOT NULL DEFAULT 0,
    error                  VARCHAR(1000),
    enviado_en             TIMESTAMPTZ,
    respuesta              VARCHAR(20) CHECK (respuesta IN ('CONFIRMO', 'CANCELO')),
    respuesta_procesada_en TIMESTAMPTZ,
    creado_en              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    FOREIGN KEY (negocio_id, turno_id) REFERENCES turno (negocio_id, id)
);
CREATE INDEX notificacion_outbox_idx ON notificacion (enviar_en) WHERE estado = 'PENDIENTE';
CREATE INDEX notificacion_turno_idx ON notificacion (negocio_id, turno_id);

CREATE TABLE panel_usuario (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id  BIGINT NOT NULL,
    usuario_id  BIGINT NOT NULL UNIQUE,
    disposicion JSONB  NOT NULL,
    FOREIGN KEY (negocio_id, usuario_id) REFERENCES usuario (negocio_id, id)
);

CREATE TABLE auditoria (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id BIGINT      NOT NULL REFERENCES negocio (id),
    usuario_id BIGINT,
    entidad    VARCHAR(40) NOT NULL,
    entidad_id BIGINT,
    accion     VARCHAR(40) NOT NULL,
    detalle    JSONB       NOT NULL DEFAULT '{}',
    creado_en  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX auditoria_idx ON auditoria (negocio_id, entidad, entidad_id);

-- Widget "Notas del equipo"
CREATE TABLE nota_equipo (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    negocio_id BIGINT       NOT NULL,
    usuario_id BIGINT       NOT NULL,
    texto      VARCHAR(400) NOT NULL,
    creado_en  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    FOREIGN KEY (negocio_id, usuario_id) REFERENCES usuario (negocio_id, id)
);
