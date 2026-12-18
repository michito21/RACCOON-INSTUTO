-- Alinear los valores de fabrica sin modificar configuraciones persistidas.
ALTER TABLE core.tb_apariencia
    ALTER COLUMN color_principal SET DEFAULT '#0080FF',
    ALTER COLUMN color_secundario SET DEFAULT '#53E0A9',
    ALTER COLUMN color_menu_lateral SET DEFAULT '#FFFFFF';
