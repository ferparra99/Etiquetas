-- Marquillas de DEMOSTRACIÓN (ficticias): una por tipo de equipo para ver su ilustración en P02.
-- NO es una migración: se carga a mano en desarrollo, sobre el «Proyecto demo» creado por V2.
--   docker compose exec -T postgres psql -U etiquetas -d etiquetas < database/sample-data/demo_marquillas.sql
-- Es idempotente: si el código DEMO ya existe, esa fila se omite.
-- El icono se elige por el nombre del equipo de origen (ver equipment-icon.ts); el destino es un rack común.
DO $$
DECLARE
    p BIGINT; t_cable BIGINT; t_equipo BIGINT;
    r RECORD;
    eq_o BIGINT; eq_d BIGINT; pt_o BIGINT; pt_d BIGINT; m BIGINT;
BEGIN
    SELECT id INTO p FROM proyecto WHERE nombre = 'Proyecto demo';
    IF p IS NULL THEN
        RAISE EXCEPTION 'No existe el «Proyecto demo» (lo crea la migración V2)';
    END IF;
    SELECT i.id INTO t_cable FROM catalogo_item i JOIN catalogo_tipo t ON t.id = i.catalogo_tipo_id
        WHERE i.proyecto_id = p AND t.clave = 'TIPO_CABLE' AND i.codigo = 'D';
    SELECT i.id INTO t_equipo FROM catalogo_item i JOIN catalogo_tipo t ON t.id = i.catalogo_tipo_id
        WHERE i.proyecto_id = p AND t.clave = 'TIPO_EQUIPO' AND i.codigo = 'GENERICO';

    FOR r IN SELECT * FROM (VALUES
        ('DEMO ROUTER',      'Router principal',  'WAN 1',     'Rack #1', '1'),
        ('DEMO SWITCH',      'Switch de red',     'Puerto 24', 'Rack #1', '2'),
        ('DEMO ENCODER',     'Encoder SDI',       'Salida 1',  'Rack #1', '3'),
        ('DEMO PC',          'PC de edición',     'NIC 1',     'Rack #1', '4'),
        ('DEMO FRAME',       'Frame de video',    'Slot 1',    'Rack #1', '5'),
        ('DEMO SERVER',      'Servidor de video', 'Puerto 1',  'Rack #1', '6'),
        ('DEMO NAS',         'NAS principal',     'Puerto 1',  'Rack #1', '7'),
        ('DEMO CONSOLA',     'Consola de audio',  'Salida A',  'Rack #1', '8'),
        ('DEMO MEZCLADOR',   'Mezclador FOH',     'Main L',    'Rack #1', '9'),
        ('DEMO INTERFAZ',    'Interfaz de audio', 'Canal 1',   'Rack #1', '10'),
        ('DEMO PREAMP',      'Preamplificador',   'Canal 1',   'Rack #1', '11'),
        ('DEMO MICROFONO',   'Micrófono 1',       'Canal 1',   'Rack #1', '12'),
        ('DEMO MONITOR',     'Monitor de video',  'HDMI 1',    'Rack #1', '13'),
        ('DEMO SWITCHER',    'Switcher de video', 'Out 1',     'Rack #1', '14'),
        ('DEMO CAMARA',      'Cámara 1',          'SDI Out',   'Rack #1', '15'),
        ('DEMO CAPTURADORA', 'Capturadora HDMI',  'Input 1',   'Rack #1', '16'),
        ('DEMO SDI',         'Convertidor SDI',   'Out 1',     'Rack #1', '17'),
        ('DEMO BLACKBOX',    'BlackBox',          'Canal 1',   'Rack #1', '18'),
        ('DEMO STAGEBOX',    'Stage Box 1',       'Input 1',   'Rack #1', '19')
    ) AS v (codigo, origen, puerto_origen, destino, puerto_destino)
    LOOP
        CONTINUE WHEN EXISTS (SELECT 1 FROM marquilla WHERE proyecto_id = p AND codigo = r.codigo);

        SELECT id INTO eq_o FROM equipo WHERE proyecto_id = p AND ubicacion_id IS NULL AND codigo = r.origen;
        IF eq_o IS NULL THEN
            INSERT INTO equipo (proyecto_id, tipo_id, codigo) VALUES (p, t_equipo, r.origen) RETURNING id INTO eq_o;
        END IF;
        SELECT id INTO eq_d FROM equipo WHERE proyecto_id = p AND ubicacion_id IS NULL AND codigo = r.destino;
        IF eq_d IS NULL THEN
            INSERT INTO equipo (proyecto_id, tipo_id, codigo) VALUES (p, t_equipo, r.destino) RETURNING id INTO eq_d;
        END IF;

        SELECT id INTO pt_o FROM puerto WHERE proyecto_id = p AND equipo_id = eq_o AND codigo = r.puerto_origen;
        IF pt_o IS NULL THEN
            INSERT INTO puerto (proyecto_id, equipo_id, codigo) VALUES (p, eq_o, r.puerto_origen) RETURNING id INTO pt_o;
        END IF;
        SELECT id INTO pt_d FROM puerto WHERE proyecto_id = p AND equipo_id = eq_d AND codigo = r.puerto_destino;
        IF pt_d IS NULL THEN
            INSERT INTO puerto (proyecto_id, equipo_id, codigo) VALUES (p, eq_d, r.puerto_destino) RETURNING id INTO pt_d;
        END IF;

        INSERT INTO marquilla (proyecto_id, codigo, texto_completo, tipo_cable_id)
        VALUES (p, r.codigo, r.codigo, t_cable) RETURNING id INTO m;
        INSERT INTO extremo (proyecto_id, marquilla_id, orden, puerto_id, texto_original, estado_resolucion)
        VALUES (p, m, 1, pt_o, r.origen, 'RESUELTO'), (p, m, 2, pt_d, r.destino, 'RESUELTO');
    END LOOP;
END $$;
