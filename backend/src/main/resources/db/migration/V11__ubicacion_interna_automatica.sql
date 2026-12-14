-- RACCOON_INSTITUTO
-- V11: Identificacion persistente de la ubicacion interna automatica.
-- No crea edificios, niveles ni ambientes; los existentes siguen siendo explicitos.
-- El servicio de ambientes por local creara el par bajo el bloqueo institucional.

ALTER TABLE core.tb_edificio
    ADD COLUMN es_automatico BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT uq_edificio_id_automatico UNIQUE (id_edificio, es_automatico);

ALTER TABLE core.tb_nivel
    ADD COLUMN es_automatico BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT fk_nivel_edificio_automatico
        FOREIGN KEY (id_edificio, es_automatico)
        REFERENCES core.tb_edificio (id_edificio, es_automatico)
        ON UPDATE RESTRICT ON DELETE RESTRICT;

-- Un unico contenedor automatico por local y un unico nivel en ese contenedor.
-- Incluye bajas logicas: no se crean nuevas series automaticas para el mismo local.
CREATE UNIQUE INDEX uq_edificio_automatico_local
    ON core.tb_edificio (id_local) WHERE es_automatico;

CREATE UNIQUE INDEX uq_nivel_automatico_edificio
    ON core.tb_nivel (id_edificio) WHERE es_automatico;

COMMENT ON COLUMN core.tb_edificio.es_automatico IS
    'Contenedor tecnico de ambientes sin ubicacion fisica explicita; gestionado por el servicio';
COMMENT ON COLUMN core.tb_nivel.es_automatico IS
    'Nivel tecnico sin piso fisico declarado; debe pertenecer a un edificio automatico';

-- La FK compuesta impide mezclar niveles explicitos con edificios automaticos
-- y viceversa. La FK de V10 se conserva. El servicio debera impedir editar o
-- eliminar manualmente estos contenedores, sincronizar sus estados al cambiar
-- el estado del local y darles baja logica al eliminar el local, solo si no
-- hay ambientes vigentes. No habilitar altas automaticas hasta implementar
-- y probar esas reglas en la API nueva y en los servicios existentes.
