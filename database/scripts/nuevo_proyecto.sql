-- Crea un proyecto con los catálogos base (tipos de cable, ubicación y equipo).
-- Uso:  psql -U etiquetas -d etiquetas -v nombre='Nombre del proyecto' -f database/scripts/nuevo_proyecto.sql
-- Después apunta la app a él con la variable de entorno ETIQUETAS_PROYECTO='Nombre del proyecto'.
-- (Con Docker: docker compose exec -T postgres psql -U etiquetas -d etiquetas -v nombre='…' < database/scripts/nuevo_proyecto.sql)
\set ON_ERROR_STOP on
BEGIN;

INSERT INTO proyecto (nombre) VALUES (:'nombre');

INSERT INTO catalogo_tipo (proyecto_id, clave, nombre)
SELECT p.id, v.clave, v.nombre
FROM proyecto p,
     (VALUES ('TIPO_CABLE',     'Tipo de cable'),
             ('TIPO_UBICACION', 'Tipo de ubicación'),
             ('TIPO_EQUIPO',    'Tipo de equipo')) AS v (clave, nombre)
WHERE p.nombre = :'nombre';

INSERT INTO catalogo_item (proyecto_id, catalogo_tipo_id, codigo, nombre)
SELECT t.proyecto_id, t.id, v.codigo, v.nombre
FROM catalogo_tipo t
JOIN proyecto p ON p.id = t.proyecto_id AND p.nombre = :'nombre'
JOIN (VALUES
        ('TIPO_CABLE',     'D',             'Datos'),
        ('TIPO_CABLE',     'V',             'Video'),
        ('TIPO_CABLE',     'CCTV',          'CCTV'),
        ('TIPO_CABLE',     'A',             'Audio'),
        ('TIPO_CABLE',     'IDC',           'Patch cord'),
        ('TIPO_UBICACION', 'RACK',          'Rack'),
        ('TIPO_UBICACION', 'MESA',          'Mesa'),
        ('TIPO_UBICACION', 'OFICINA',       'Oficina'),
        ('TIPO_UBICACION', 'SALA_EDICION',  'Sala de edición'),
        ('TIPO_UBICACION', 'WALLBOX',       'Wallbox'),
        ('TIPO_UBICACION', 'AREA',          'Área'),
        ('TIPO_EQUIPO',    'PATCH_DJF',     'Patch panel DJF'),
        ('TIPO_EQUIPO',    'PATCH_VJF',     'Patch panel VJF'),
        ('TIPO_EQUIPO',    'PATCH_RED',     'Patch panel de red'),
        ('TIPO_EQUIPO',    'TOMA_RED',      'Toma de red'),
        ('TIPO_EQUIPO',    'TOMA_VIDEO',    'Toma de video'),
        ('TIPO_EQUIPO',    'PANEL_WALLBOX', 'Panel de wallbox'),
        ('TIPO_EQUIPO',    'FRAME',         'Frame'),
        ('TIPO_EQUIPO',    'TARJETA',       'Tarjeta'),
        ('TIPO_EQUIPO',    'CAMARA',        'Cámara'),
        ('TIPO_EQUIPO',    'GENERICO',      'Equipo genérico')
     ) AS v (clave, codigo, nombre) ON v.clave = t.clave;

COMMIT;
