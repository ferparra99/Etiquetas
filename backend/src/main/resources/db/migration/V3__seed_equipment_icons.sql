-- Marquillas de DEMOSTRACIÓN: una por tipo de equipo para ver su ilustración en P02.
-- El icono se elige por `origin_location` (ver equipment-icon.ts); el destino es un rack común.
INSERT INTO cable (project_id, code, cable_type, origin_location, origin_detail, destination_location, destination_detail)
SELECT p.id, c.code, c.cable_type, c.o_loc, c.o_det, c.d_loc, c.d_det
FROM project p,
     (VALUES
        ('DEMO ROUTER',      'Demo Router',      'Router principal',  'WAN 1',    'Rack #1', 'Puerto 1'),
        ('DEMO SWITCH',      'Demo Switch',      'Switch de red',     'Puerto 24', 'Rack #1', 'Puerto 2'),
        ('DEMO ENCODER',     'Demo Encoder',     'Encoder SDI',       'Salida 1',  'Rack #1', 'Puerto 3'),
        ('DEMO PC',          'Demo PC',          'PC de edición',     'NIC 1',     'Rack #1', 'Puerto 4'),
        ('DEMO FRAME',       'Demo Frame',       'Frame de video',    'Slot 1',    'Rack #1', 'Puerto 5'),
        ('DEMO SERVER',      'Demo Server',      'Servidor de video', 'Puerto 1',  'Rack #1', 'Puerto 6'),
        ('DEMO NAS',         'Demo NAS',         'NAS principal',     'Puerto 1',  'Rack #1', 'Puerto 7'),
        ('DEMO CONSOLA',     'Demo Consola',     'Consola de audio',  'Salida A',  'Rack #1', 'Puerto 8'),
        ('DEMO MEZCLADOR',   'Demo Mezclador',   'Mezclador FOH',     'Main L',    'Rack #1', 'Puerto 9'),
        ('DEMO INTERFAZ',    'Demo Interfaz',    'Interfaz de audio', 'Canal 1',   'Rack #1', 'Puerto 10'),
        ('DEMO PREAMP',      'Demo Preamp',      'Preamplificador',   'Canal 1',   'Rack #1', 'Puerto 11'),
        ('DEMO MICROFONO',   'Demo Micrófono',   'Micrófono 1',       'Canal 1',   'Rack #1', 'Puerto 12'),
        ('DEMO MONITOR',     'Demo Monitor',     'Monitor de video',  'HDMI 1',    'Rack #1', 'Puerto 13'),
        ('DEMO SWITCHER',    'Demo Switcher',    'Switcher de video', 'Out 1',     'Rack #1', 'Puerto 14'),
        ('DEMO CAMARA',      'Demo Cámara',      'Cámara 1',          'SDI Out',   'Rack #1', 'Puerto 15'),
        ('DEMO CAPTURADORA', 'Demo Capturadora', 'Capturadora HDMI',  'Input 1',   'Rack #1', 'Puerto 16'),
        ('DEMO SDI',         'Demo SDI',         'Convertidor SDI',   'Out 1',     'Rack #1', 'Puerto 17'),
        ('DEMO BLACKBOX',    'Demo BlackBox',    'BlackBox',          'Canal 1',   'Rack #1', 'Puerto 18'),
        ('DEMO STAGEBOX',    'Demo StageBox',    'Stage Box 1',       'Input 1',   'Rack #1', 'Puerto 19')
     ) AS c (code, cable_type, o_loc, o_det, d_loc, d_det)
WHERE p.name = 'Proyecto demo'
ON CONFLICT (project_id, code) DO NOTHING;
