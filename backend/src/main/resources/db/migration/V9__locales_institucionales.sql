-- RACCOON_INSTITUTO
-- V9: Locales fisicos de las sedes institucionales.
-- Sin datos de una institucion concreta y sin cambios a V1-V8.

CREATE TABLE core.tb_local (
    id_local BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_sede BIGINT NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    pais VARCHAR(2) NOT NULL,
    division_administrativa_1 VARCHAR(150),
    division_administrativa_2 VARCHAR(150),
    localidad VARCHAR(150) NOT NULL,
    distrito VARCHAR(150) NOT NULL,
    direccion VARCHAR(500) NOT NULL,
    referencia VARCHAR(500),
    codigo_postal VARCHAR(20),
    sistema_codigo_ubicacion VARCHAR(40),
    codigo_ubicacion VARCHAR(40),
    latitud NUMERIC(9,6),
    longitud NUMERIC(9,6),
    telefono VARCHAR(15),
    correo VARCHAR(255),

    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    creado_por BIGINT NOT NULL,
    actualizado_por BIGINT NOT NULL,
    fecha_eliminacion TIMESTAMPTZ,
    eliminado_por BIGINT,

    CONSTRAINT fk_local_sede FOREIGN KEY (id_sede)
        REFERENCES core.tb_sede (id_sede) ON DELETE RESTRICT,
    CONSTRAINT fk_local_creado_por FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_local_actualizado_por FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    CONSTRAINT fk_local_eliminado_por FOREIGN KEY (eliminado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    -- Una institucion por instalacion. La reserva incluye bajas logicas.
    CONSTRAINT uq_local_codigo UNIQUE (codigo),
    CONSTRAINT ck_local_codigo CHECK (codigo ~ '^[A-Z0-9][A-Z0-9._-]{0,39}$'),
    CONSTRAINT ck_local_nombre CHECK (nombre = btrim(nombre) AND nombre <> ''),
    CONSTRAINT ck_local_pais CHECK (pais ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_local_localidad CHECK (localidad = btrim(localidad) AND localidad <> ''),
    CONSTRAINT ck_local_distrito CHECK (distrito = btrim(distrito) AND distrito <> ''),
    CONSTRAINT ck_local_direccion CHECK (direccion = btrim(direccion) AND direccion <> ''),
    CONSTRAINT ck_local_telefono CHECK (telefono IS NULL OR telefono ~ '^[0-9]{6,15}$'),
    CONSTRAINT ck_local_correo CHECK (correo IS NULL OR
        correo ~ '^[^[:space:]@]+@[^[:space:]@.]+([.][^[:space:]@.]+)+$'),
    CONSTRAINT ck_local_ubicacion CHECK (
        (sistema_codigo_ubicacion IS NULL AND codigo_ubicacion IS NULL)
        OR (sistema_codigo_ubicacion IS NOT NULL AND codigo_ubicacion IS NOT NULL
            AND sistema_codigo_ubicacion = btrim(sistema_codigo_ubicacion)
            AND sistema_codigo_ubicacion <> ''
            AND codigo_ubicacion = btrim(codigo_ubicacion)
            AND codigo_ubicacion <> '')
    ),
    CONSTRAINT ck_local_coordenadas CHECK (
        (latitud IS NULL AND longitud IS NULL)
        OR (latitud IS NOT NULL AND longitud IS NOT NULL
            AND latitud BETWEEN -90 AND 90
            AND longitud BETWEEN -180 AND 180)
    ),
    CONSTRAINT ck_local_fechas CHECK (fecha_actualizacion >= fecha_creacion),
    CONSTRAINT ck_local_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND NOT activo
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    )
);

CREATE INDEX idx_local_sede_activo ON core.tb_local (id_sede, activo);

COMMENT ON TABLE core.tb_local IS
    'Ubicaciones fisicas de una sede; conserva referencias y bajas logicas';
COMMENT ON COLUMN core.tb_local.codigo IS
    'Codigo institucional inmutable asignado por el servicio, incluso tras baja logica';
COMMENT ON COLUMN core.tb_local.localidad IS
    'Ciudad o pueblo de la ubicacion fisica';
COMMENT ON COLUMN core.tb_local.distrito IS
    'Distrito o zona de la ubicacion fisica, sin catalogo obligatorio por ahora';
COMMENT ON COLUMN core.tb_local.codigo_ubicacion IS
    'Codigo territorial opcional, textual para conservar ceros iniciales';
COMMENT ON COLUMN core.tb_local.telefono IS
    'Telefono textual de 6 a 15 digitos; conserva ceros iniciales';

-- Las reglas de ciclo de vida entre sede y local se incorporaran en la API
-- de locales y en SedeService bajo el mismo bloqueo transaccional institucional,
-- antes de habilitar cualquier operacion de escritura sobre locales.
