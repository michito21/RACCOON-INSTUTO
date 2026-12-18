-- ==================================================
-- RACCOON_INSTITUTO
-- V7: Sedes institucionales
-- ==================================================

CREATE TABLE core.tb_sede (
    id_sede BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_institucion BIGINT NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    principal BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    pais VARCHAR(2) NOT NULL,
    division_administrativa_1 VARCHAR(150),
    division_administrativa_2 VARCHAR(150),
    localidad VARCHAR(150),
    direccion VARCHAR(500),
    codigo_postal VARCHAR(20),
    sistema_codigo_ubicacion VARCHAR(40),
    codigo_ubicacion VARCHAR(40),
    latitud NUMERIC(9,6),
    longitud NUMERIC(9,6),
    telefono VARCHAR(40),
    correo VARCHAR(255),

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,

    CONSTRAINT fk_sede_institucion FOREIGN KEY (id_institucion)
        REFERENCES core.tb_institucion (id_institucion),
    CONSTRAINT fk_sede_creado_por FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_sede_actualizado_por FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT uq_sede_institucion_codigo UNIQUE (id_institucion, codigo),
    CONSTRAINT ck_sede_codigo
        CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_sede_nombre
        CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_sede_principal_activa
        CHECK (NOT principal OR activo),
    CONSTRAINT ck_sede_pais CHECK (pais ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_sede_ubicacion
        CHECK (
            (sistema_codigo_ubicacion IS NULL AND codigo_ubicacion IS NULL)
            OR
            (sistema_codigo_ubicacion IS NOT NULL AND codigo_ubicacion IS NOT NULL
                AND sistema_codigo_ubicacion = btrim(sistema_codigo_ubicacion)
                AND sistema_codigo_ubicacion <> ''
                AND codigo_ubicacion = btrim(codigo_ubicacion)
                AND codigo_ubicacion <> '')
        ),
    CONSTRAINT ck_sede_coordenadas
        CHECK (
            (latitud IS NULL AND longitud IS NULL)
            OR
            (latitud IS NOT NULL AND longitud IS NOT NULL
                AND latitud BETWEEN -90 AND 90
                AND longitud BETWEEN -180 AND 180)
        ),
    CONSTRAINT ck_sede_fechas CHECK (fecha_actualizacion >= fecha_creacion)
);

-- Puede no existir sede principal durante la configuracion inicial.
-- No permite dos sedes principales ni siquiera con escrituras concurrentes.
CREATE UNIQUE INDEX uq_sede_principal_institucion
    ON core.tb_sede (id_institucion)
    WHERE principal;

CREATE INDEX idx_sede_institucion_activo
    ON core.tb_sede (id_institucion, activo);

COMMENT ON TABLE core.tb_sede IS
    'Sedes institucionales; la baja funcional conserva las referencias historicas';
COMMENT ON COLUMN core.tb_sede.codigo IS
    'Codigo institucional canonico en mayusculas; reservado aun si la sede esta inactiva';
COMMENT ON COLUMN core.tb_sede.pais IS
    'Codigo ISO 3166-1 alfa-2; validar contra catalogo en la API';
COMMENT ON COLUMN core.tb_sede.sistema_codigo_ubicacion IS
    'Identificador opcional del sistema territorial, por ejemplo UBIGEO';
COMMENT ON COLUMN core.tb_sede.codigo_ubicacion IS
    'Codigo territorial textual; conserva ceros iniciales';
COMMENT ON COLUMN core.tb_sede.latitud IS
    'Latitud geografica WGS84 en grados decimales; no usar codigos heredados';
COMMENT ON COLUMN core.tb_sede.longitud IS
    'Longitud geografica WGS84 en grados decimales; no usar codigos heredados';

-- No importar ni sembrar sedes de una institucion particular en Flyway.
-- Las equivalencias de origen se gestionaran en lotes de migracion separados.
