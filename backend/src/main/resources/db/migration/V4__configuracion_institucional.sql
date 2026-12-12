
-- ==================================================
-- RACCOON_INSTITUTO
-- V4: Configuracion institucional
-- ==================================================

CREATE TABLE core.tb_institucion (

    id_institucion BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    razon_social VARCHAR(250) NOT NULL,

    nombre_comercial VARCHAR(200) NOT NULL,

    nombre_abreviado VARCHAR(80),

    ruc VARCHAR(11) NOT NULL,

    direccion VARCHAR(500),

    telefono VARCHAR(50),

    correo_institucional VARCHAR(254),

    sitio_web VARCHAR(500),

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    fecha_actualizacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    creado_por BIGINT NOT NULL,

    actualizado_por BIGINT NOT NULL,

    -- Solo una institucion por instalacion.

    CONSTRAINT ck_institucion_unica
        CHECK (id_institucion = 1),

    CONSTRAINT uq_institucion_ruc
        UNIQUE (ruc),

    CONSTRAINT ck_institucion_ruc
        CHECK (ruc ~ '^[0-9]{11}$'),

    CONSTRAINT ck_institucion_razon_social
        CHECK (btrim(razon_social) <> ''),

    CONSTRAINT ck_institucion_nombre_comercial
        CHECK (btrim(nombre_comercial) <> ''),

    CONSTRAINT fk_institucion_creado_por
        FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT fk_institucion_actualizado_por
        FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario)

);

-- La institucion es un registro unico.
-- Evitar secuencias innecesarias para su identificador.

ALTER TABLE core.tb_institucion
    ALTER COLUMN id_institucion DROP IDENTITY;

ALTER TABLE core.tb_institucion
    ALTER COLUMN id_institucion SET DEFAULT 1;

-- ==================================================
-- DOCUMENTACION
-- ==================================================

COMMENT ON TABLE core.tb_institucion IS
    'Datos generales de la institucion propietaria de la instalacion RACCOON';

COMMENT ON COLUMN core.tb_institucion.razon_social IS
    'Denominacion legal de la institucion';

COMMENT ON COLUMN core.tb_institucion.nombre_comercial IS
    'Nombre institucional visible para los usuarios';

COMMENT ON COLUMN core.tb_institucion.nombre_abreviado IS
    'Nombre corto utilizado en interfaces y reportes';

COMMENT ON COLUMN core.tb_institucion.ruc IS
    'Registro Unico de Contribuyentes de la institucion';

COMMENT ON COLUMN core.tb_institucion.creado_por IS
    'Usuario institucional responsable del registro inicial';

COMMENT ON COLUMN core.tb_institucion.actualizado_por IS
    'Usuario institucional responsable de la ultima modificacion';
