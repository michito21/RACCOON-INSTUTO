-- RACCOON_INSTITUTO
-- V10: Edificios, niveles, tipos de ambiente y ambientes institucionales.
-- Una institucion por instalacion. Sin datos institucionales precargados.
-- No modifica las migraciones V1-V9 ni las filas existentes.

CREATE TABLE core.tb_edificio (
    id_edificio BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_local BIGINT NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    descripcion VARCHAR(500),
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,
    fecha_eliminacion TIMESTAMPTZ,
    eliminado_por BIGINT,

    CONSTRAINT fk_edificio_local FOREIGN KEY (id_local) REFERENCES core.tb_local (id_local) ON DELETE RESTRICT,
    CONSTRAINT fk_edificio_creado_por FOREIGN KEY (creado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_edificio_actualizado_por FOREIGN KEY (actualizado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_edificio_eliminado_por FOREIGN KEY (eliminado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT uq_edificio_codigo UNIQUE (id_local, codigo),
    CONSTRAINT ck_edificio_codigo CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_edificio_nombre CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_edificio_fechas CHECK (fecha_actualizacion >= fecha_creacion),
    CONSTRAINT ck_edificio_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND NOT activo
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    )
);

CREATE TABLE core.tb_nivel (
    id_nivel BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_edificio BIGINT NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    orden INTEGER NOT NULL DEFAULT 0,
    descripcion VARCHAR(500),
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,
    fecha_eliminacion TIMESTAMPTZ,
    eliminado_por BIGINT,

    CONSTRAINT fk_nivel_edificio FOREIGN KEY (id_edificio) REFERENCES core.tb_edificio (id_edificio) ON DELETE RESTRICT,
    CONSTRAINT fk_nivel_creado_por FOREIGN KEY (creado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_nivel_actualizado_por FOREIGN KEY (actualizado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_nivel_eliminado_por FOREIGN KEY (eliminado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT uq_nivel_codigo UNIQUE (id_edificio, codigo),
    CONSTRAINT ck_nivel_codigo CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_nivel_nombre CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_nivel_fechas CHECK (fecha_actualizacion >= fecha_creacion),
    CONSTRAINT ck_nivel_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND NOT activo
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    )
);

CREATE TABLE core.tb_tipo_ambiente (
    id_tipo_ambiente BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    descripcion VARCHAR(500),
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,
    fecha_eliminacion TIMESTAMPTZ,
    eliminado_por BIGINT,

    CONSTRAINT fk_tipo_ambiente_creado_por FOREIGN KEY (creado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_tipo_ambiente_actualizado_por FOREIGN KEY (actualizado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_tipo_ambiente_eliminado_por FOREIGN KEY (eliminado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT uq_tipo_ambiente_codigo UNIQUE (codigo),
    CONSTRAINT ck_tipo_ambiente_codigo CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_tipo_ambiente_nombre CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_tipo_ambiente_fechas CHECK (fecha_actualizacion >= fecha_creacion),
    CONSTRAINT ck_tipo_ambiente_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND NOT activo
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    )
);

CREATE TABLE core.tb_ambiente (
    id_ambiente BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_nivel BIGINT NOT NULL,
    id_tipo_ambiente BIGINT NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    descripcion VARCHAR(500),
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    aforo_maximo INTEGER,
    capacidad_academica INTEGER,

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,
    fecha_eliminacion TIMESTAMPTZ,
    eliminado_por BIGINT,

    CONSTRAINT fk_ambiente_nivel FOREIGN KEY (id_nivel) REFERENCES core.tb_nivel (id_nivel) ON DELETE RESTRICT,
    CONSTRAINT fk_ambiente_tipo FOREIGN KEY (id_tipo_ambiente) REFERENCES core.tb_tipo_ambiente (id_tipo_ambiente) ON DELETE RESTRICT,
    CONSTRAINT ck_ambiente_estado CHECK (estado IN ('ACTIVO', 'INACTIVO', 'MANTENIMIENTO')),
    CONSTRAINT ck_ambiente_aforo CHECK (aforo_maximo IS NULL OR aforo_maximo > 0),
    CONSTRAINT ck_ambiente_capacidad CHECK (capacidad_academica IS NULL OR capacidad_academica >= 0),
    CONSTRAINT ck_ambiente_capacidad_aforo CHECK (
        aforo_maximo IS NULL OR capacidad_academica IS NULL
        OR capacidad_academica <= aforo_maximo
    ),
    CONSTRAINT fk_ambiente_creado_por FOREIGN KEY (creado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_ambiente_actualizado_por FOREIGN KEY (actualizado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_ambiente_eliminado_por FOREIGN KEY (eliminado_por) REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT uq_ambiente_codigo UNIQUE (id_nivel, codigo),
    CONSTRAINT ck_ambiente_codigo CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_ambiente_nombre CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_ambiente_fechas CHECK (fecha_actualizacion >= fecha_creacion),
    CONSTRAINT ck_ambiente_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND estado = 'INACTIVO'
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    )
);

-- Los indices de unicidad tambien cubren las FK del arbol por su primera columna.
CREATE INDEX idx_edificio_local_activo ON core.tb_edificio (id_local, activo);
CREATE INDEX idx_nivel_edificio_orden ON core.tb_nivel (id_edificio, orden);
CREATE INDEX idx_ambiente_nivel_estado ON core.tb_ambiente (id_nivel, estado);
CREATE INDEX idx_ambiente_tipo ON core.tb_ambiente (id_tipo_ambiente);

COMMENT ON TABLE core.tb_edificio IS 'Edificio, bloque o sector fisico de un local';
COMMENT ON TABLE core.tb_nivel IS 'Piso o nivel de un edificio; admite sotanos, entrepisos y sectores abiertos';
COMMENT ON COLUMN core.tb_nivel.orden IS 'Orden de presentacion; permite negativos y no identifica un piso de forma unica';
COMMENT ON TABLE core.tb_tipo_ambiente IS 'Catalogo institucional configurable de tipos de espacios';
COMMENT ON TABLE core.tb_ambiente IS 'Espacio fisico dentro de un nivel, con historial y baja logica';
COMMENT ON COLUMN core.tb_ambiente.aforo_maximo IS 'Aforo registrado por la institucion; NULL significa no informado';
COMMENT ON COLUMN core.tb_ambiente.capacidad_academica IS 'Cupos academicos operativos; NULL significa no informado y cero no asignable';
COMMENT ON COLUMN core.tb_ambiente.codigo IS 'Codigo inmutable dentro del nivel; incluye reserva tras baja logica';

-- Las reglas de ciclo de vida entre entidades se aplicaran en los servicios
-- bajo el bloqueo transaccional institucional existente, antes de habilitar
-- las escrituras. Las FK impiden bajas fisicas con referencias, pero no
-- sustituyen las comprobaciones de estado y baja logica de los servicios.
