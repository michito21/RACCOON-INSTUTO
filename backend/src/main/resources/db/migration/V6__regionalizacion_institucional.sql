-- ==================================================
-- RACCOON_INSTITUTO
-- V6: Regionalizacion institucional
-- ==================================================

CREATE TABLE core.tb_regionalizacion (

    id_institucion BIGINT PRIMARY KEY,

    pais VARCHAR(2) NOT NULL,
    locale VARCHAR(64) NOT NULL,
    moneda VARCHAR(3) NOT NULL,
    zona_horaria VARCHAR(128) NOT NULL,
    formato_fecha VARCHAR(10) NOT NULL,
    formato_hora SMALLINT NOT NULL,

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,

    CONSTRAINT fk_regionalizacion_institucion
        FOREIGN KEY (id_institucion)
        REFERENCES core.tb_institucion (id_institucion),

    CONSTRAINT fk_regionalizacion_creado_por
        FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT fk_regionalizacion_actualizado_por
        FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT ck_regionalizacion_pais
        CHECK (pais ~ '^[A-Z]{2}$'),

    CONSTRAINT ck_regionalizacion_locale
        CHECK (locale ~ '^[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*$'),

    CONSTRAINT ck_regionalizacion_moneda
        CHECK (moneda ~ '^[A-Z]{3}$'),

    CONSTRAINT ck_regionalizacion_zona
        CHECK (btrim(zona_horaria) <> '' AND zona_horaria = btrim(zona_horaria)),

    CONSTRAINT ck_regionalizacion_formato_fecha
        CHECK (formato_fecha IN ('dd/MM/yyyy', 'MM/dd/yyyy', 'yyyy-MM-dd')),

    CONSTRAINT ck_regionalizacion_formato_hora
        CHECK (formato_hora IN (12, 24)),

    CONSTRAINT ck_regionalizacion_fechas
        CHECK (fecha_actualizacion >= fecha_creacion)

);

COMMENT ON TABLE core.tb_regionalizacion IS
    'Preferencias regionales de la institucion; ausencia de fila significa no configurada';

COMMENT ON COLUMN core.tb_regionalizacion.pais IS
    'Codigo de pais ISO 3166-1 alfa-2';

COMMENT ON COLUMN core.tb_regionalizacion.locale IS
    'Etiqueta regional BCP 47 para formatos; no implica traduccion de la interfaz';

COMMENT ON COLUMN core.tb_regionalizacion.moneda IS
    'Codigo de moneda institucional ISO 4217; no convierte importes existentes';

COMMENT ON COLUMN core.tb_regionalizacion.zona_horaria IS
    'Identificador de zona horaria IANA; no cambia la zona de la base de datos';

COMMENT ON COLUMN core.tb_regionalizacion.formato_fecha IS
    'Patron de presentacion de fechas permitido por RACCOON';

COMMENT ON COLUMN core.tb_regionalizacion.formato_hora IS
    'Ciclo de presentacion de horas: 12 o 24';

-- Sin datos iniciales: las preferencias se registran mediante la API administrativa.
-- La API validara pertenencia a los catalogos de pais, locale, moneda y zona horaria.
