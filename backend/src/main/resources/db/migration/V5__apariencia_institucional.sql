
-- ==================================================
-- RACCOON_INSTITUTO
-- V5: Apariencia e identidad visual institucional
-- ==================================================

-- ==================================================
-- 1. CONFIGURACION DE APARIENCIA
-- ==================================================

CREATE TABLE core.tb_apariencia (

    id_institucion BIGINT PRIMARY KEY,

    nombre_plataforma VARCHAR(150),

    titulo_navegador VARCHAR(150),

    color_principal VARCHAR(7) NOT NULL
        DEFAULT '#1D4ED8',

    color_secundario VARCHAR(7) NOT NULL
        DEFAULT '#06B6D4',

    color_menu_lateral VARCHAR(7) NOT NULL
        DEFAULT '#0F172A',

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    fecha_actualizacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    creado_por BIGINT NOT NULL,

    actualizado_por BIGINT NOT NULL,

    CONSTRAINT fk_apariencia_institucion
        FOREIGN KEY (id_institucion)
        REFERENCES core.tb_institucion (id_institucion),

    CONSTRAINT fk_apariencia_creado_por
        FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT fk_apariencia_actualizado_por
        FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT ck_apariencia_nombre
        CHECK (
            nombre_plataforma IS NULL
            OR btrim(nombre_plataforma) <> ''
        ),

    CONSTRAINT ck_apariencia_titulo
        CHECK (
            titulo_navegador IS NULL
            OR btrim(titulo_navegador) <> ''
        ),

    CONSTRAINT ck_apariencia_color_principal
        CHECK (
            color_principal ~ '^#[0-9A-Fa-f]{6}$'
        ),

    CONSTRAINT ck_apariencia_color_secundario
        CHECK (
            color_secundario ~ '^#[0-9A-Fa-f]{6}$'
        ),

    CONSTRAINT ck_apariencia_color_menu
        CHECK (
            color_menu_lateral ~ '^#[0-9A-Fa-f]{6}$'
        ),

    CONSTRAINT ck_apariencia_fechas
        CHECK (
            fecha_actualizacion >= fecha_creacion
        )

);

-- ==================================================
-- 2. RECURSOS VISUALES INSTITUCIONALES
-- ==================================================

CREATE TABLE core.tb_recurso_visual (

    id_recurso BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    id_institucion BIGINT NOT NULL,

    tipo VARCHAR(30) NOT NULL,

    tipo_mime VARCHAR(50) NOT NULL,

    contenido BYTEA NOT NULL,

    tamano_bytes INTEGER GENERATED ALWAYS AS (
        octet_length(contenido)
    ) STORED,

    ancho INTEGER NOT NULL,

    alto INTEGER NOT NULL,

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    fecha_actualizacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    creado_por BIGINT NOT NULL,

    actualizado_por BIGINT NOT NULL,

    CONSTRAINT fk_recurso_visual_institucion
        FOREIGN KEY (id_institucion)
        REFERENCES core.tb_institucion (id_institucion),

    CONSTRAINT fk_recurso_visual_creado_por
        FOREIGN KEY (creado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT fk_recurso_visual_actualizado_por
        FOREIGN KEY (actualizado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT uq_recurso_visual_tipo
        UNIQUE (id_institucion, tipo),

    CONSTRAINT ck_recurso_visual_tipo
        CHECK (
            tipo IN (
                'LOGOTIPO',
                'LOGOTIPO_OSCURO',
                'FAVICON'
            )
        ),

    CONSTRAINT ck_recurso_visual_mime
        CHECK (
            tipo_mime IN (
                'image/png',
                'image/jpeg'
            )
        ),

    CONSTRAINT ck_recurso_visual_tamano
        CHECK (
            tamano_bytes BETWEEN 1 AND 2097152
        ),

    CONSTRAINT ck_recurso_visual_dimensiones
        CHECK (
            ancho BETWEEN 1 AND 2048
            AND alto BETWEEN 1 AND 2048
        ),

    CONSTRAINT ck_recurso_visual_favicon
        CHECK (
            tipo <> 'FAVICON'
            OR (
                tipo_mime = 'image/png'
                AND tamano_bytes <= 524288
                AND ancho <= 512
                AND alto <= 512
                AND ancho = alto
            )
        ),

    CONSTRAINT ck_recurso_visual_fechas
        CHECK (
            fecha_actualizacion >= fecha_creacion
        )

);

-- ==================================================
-- 3. DOCUMENTACION
-- ==================================================

COMMENT ON TABLE core.tb_apariencia IS
    'Configuracion de identidad visual de la institucion';

COMMENT ON COLUMN core.tb_apariencia.nombre_plataforma IS
    'Nombre personalizado de la plataforma';

COMMENT ON COLUMN core.tb_apariencia.titulo_navegador IS
    'Titulo personalizado mostrado en el navegador';

COMMENT ON COLUMN core.tb_apariencia.color_principal IS
    'Color principal en formato hexadecimal RGB';

COMMENT ON COLUMN core.tb_apariencia.color_secundario IS
    'Color secundario en formato hexadecimal RGB';

COMMENT ON COLUMN core.tb_apariencia.color_menu_lateral IS
    'Color de fondo del menu lateral';

COMMENT ON TABLE core.tb_recurso_visual IS
    'Recursos binarios de identidad visual institucional';

COMMENT ON COLUMN core.tb_recurso_visual.tipo IS
    'Tipo de recurso: logotipo, logotipo oscuro o favicon';

COMMENT ON COLUMN core.tb_recurso_visual.contenido IS
    'Contenido binario de la imagen validada';

COMMENT ON COLUMN core.tb_recurso_visual.tamano_bytes IS
    'Tamano calculado automaticamente por PostgreSQL';

COMMENT ON COLUMN core.tb_recurso_visual.ancho IS
    'Ancho de la imagen en pixeles';

COMMENT ON COLUMN core.tb_recurso_visual.alto IS
    'Alto de la imagen en pixeles';
