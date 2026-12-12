
-- ==================================================
-- RACCOON_INSTITUTO
-- V3: Autorizacion institucional inicial
-- ==================================================

CREATE SCHEMA seguridad;

-- ==================================================
-- USUARIOS INSTITUCIONALES
-- ==================================================

CREATE TABLE seguridad.tb_usuario (

    id_usuario BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    nombre_visible VARCHAR(200) NOT NULL,

    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT ck_usuario_nombre
        CHECK (btrim(nombre_visible) <> '')
);

-- ==================================================
-- IDENTIDADES AUTENTICADAS
-- ==================================================

CREATE TABLE seguridad.tb_identidad (

    id_identidad BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    id_usuario BIGINT NOT NULL,

    emisor VARCHAR(500) NOT NULL,

    sujeto VARCHAR(255) NOT NULL,

    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_identidad_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT uq_identidad_oidc
        UNIQUE (emisor, sujeto),

    CONSTRAINT ck_identidad_emisor
        CHECK (btrim(emisor) <> ''),

    CONSTRAINT ck_identidad_sujeto
        CHECK (btrim(sujeto) <> '')
);

CREATE INDEX ix_identidad_usuario
    ON seguridad.tb_identidad (id_usuario);

-- ==================================================
-- ROLES INSTITUCIONALES
-- ==================================================

CREATE TABLE seguridad.tb_rol (

    id_rol BIGINT GENERATED ALWAYS AS IDENTITY
        PRIMARY KEY,

    codigo VARCHAR(80) NOT NULL UNIQUE,

    nombre VARCHAR(150) NOT NULL,

    descripcion VARCHAR(500),

    activo BOOLEAN NOT NULL DEFAULT TRUE,

    fecha_creacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT ck_rol_codigo
        CHECK (codigo ~ '^[A-Z][A-Z0-9_]*$')
);

-- ==================================================
-- ASIGNACION DE ROLES
-- ==================================================

CREATE TABLE seguridad.tb_usuario_rol (

    id_usuario BIGINT NOT NULL,

    id_rol BIGINT NOT NULL,

    fecha_asignacion TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_usuario_rol
        PRIMARY KEY (id_usuario, id_rol),

    CONSTRAINT fk_usuario_rol_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES seguridad.tb_usuario (id_usuario),

    CONSTRAINT fk_usuario_rol_rol
        FOREIGN KEY (id_rol)
        REFERENCES seguridad.tb_rol (id_rol)
);

CREATE INDEX ix_usuario_rol_rol
    ON seguridad.tb_usuario_rol (id_rol);

-- ==================================================
-- ROL INSTITUCIONAL INICIAL
-- ==================================================

INSERT INTO seguridad.tb_rol (
    codigo,
    nombre,
    descripcion
)
VALUES (
    'ADMINISTRADOR_INSTITUCIONAL',
    'Administrador institucional',
    'Responsable de la configuracion institucional'
);

-- ==================================================
-- DOCUMENTACION
-- ==================================================

COMMENT ON TABLE seguridad.tb_usuario IS
    'Usuarios autorizados dentro de RACCOON';

COMMENT ON TABLE seguridad.tb_identidad IS
    'Identidades externas vinculadas a usuarios institucionales';

COMMENT ON COLUMN seguridad.tb_identidad.emisor IS
    'Identificador issuer del proveedor OpenID Connect';

COMMENT ON COLUMN seguridad.tb_identidad.sujeto IS
    'Identificador subject estable del usuario OIDC';

COMMENT ON TABLE seguridad.tb_rol IS
    'Catalogo de roles institucionales';

COMMENT ON TABLE seguridad.tb_usuario_rol IS
    'Asignacion de roles a usuarios institucionales';
