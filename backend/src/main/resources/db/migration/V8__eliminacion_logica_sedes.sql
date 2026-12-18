-- RACCOON_INSTITUTO: baja logica y auditoria de sedes.
-- No elimina registros ni altera la unicidad de los codigos existentes.
ALTER TABLE core.tb_sede
    ADD COLUMN fecha_eliminacion TIMESTAMPTZ,
    ADD COLUMN eliminado_por BIGINT,
    ADD CONSTRAINT fk_sede_eliminado_por FOREIGN KEY (eliminado_por)
        REFERENCES seguridad.tb_usuario (id_usuario),
    ADD CONSTRAINT ck_sede_eliminacion CHECK (
        (fecha_eliminacion IS NULL AND eliminado_por IS NULL)
        OR (fecha_eliminacion IS NOT NULL AND eliminado_por IS NOT NULL
            AND NOT activo AND NOT principal
            AND fecha_eliminacion >= fecha_creacion
            AND fecha_eliminacion <= fecha_actualizacion)
    );

COMMENT ON COLUMN core.tb_sede.fecha_eliminacion IS
    'Baja logica irreversible desde el directorio; conserva codigo e historial';
COMMENT ON COLUMN core.tb_sede.eliminado_por IS
    'Usuario institucional responsable de la baja logica';
