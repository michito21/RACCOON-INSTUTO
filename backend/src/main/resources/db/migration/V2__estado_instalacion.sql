
-- ==================================================
-- RACCOON_INSTITUTO
-- V2: Estado de configuracion institucional
-- ==================================================

CREATE TABLE core.tb_instalacion (

    id SMALLINT PRIMARY KEY DEFAULT 1,

    estado VARCHAR(20) NOT NULL
        DEFAULT 'PENDIENTE',

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    fecha_configuracion TIMESTAMPTZ,

    CONSTRAINT ck_instalacion_registro_unico
        CHECK (id = 1),

    CONSTRAINT ck_instalacion_estado
        CHECK (estado IN (
            'PENDIENTE',
            'CONFIGURADA'
        )),

    CONSTRAINT ck_instalacion_fecha_configuracion
        CHECK (
            (estado = 'PENDIENTE'
                AND fecha_configuracion IS NULL)
            OR
            (estado = 'CONFIGURADA'
                AND fecha_configuracion IS NOT NULL)
        )
);

COMMENT ON TABLE core.tb_instalacion IS
    'Estado de configuracion institucional del sistema';

COMMENT ON COLUMN core.tb_instalacion.estado IS
    'Estado persistente de la configuracion institucional';

INSERT INTO core.tb_instalacion (
    id,
    estado
)
VALUES (
    1,
    'PENDIENTE'
);
