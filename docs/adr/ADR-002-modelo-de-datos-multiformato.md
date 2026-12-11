# ADR-002 — Modelo de datos multi-formato y multiusuario (BD v5)

**Estado:** aprobado en conversación · **pendiente de implementar** (fase R1)

## Contexto
El prototipo guarda cada cable en una tabla plana (`cable`) con origen y destino como texto libre. Los formatos reales de marquilla son **varias familias con estructura distinta**, cada proyecto puede tener los suyos, hay marquillas de **patch cords** que se vinculan a otras, y debe poder haber varios usuarios sin mezclar datos.

## Decisión
- Jerarquía: `usuario → proyecto → formato → marquilla (una fila por cable) → extremo (origen / destino)`.
- **Formatos como datos:** cada formato guarda una expresión regular con **grupos con nombre**; los grupos alimentan los catálogos del proyecto (equipo, tipo de cable, zona, ubicación).
- **Catálogos por proyecto** (equipo, tipo de cable, zona, ubicación) para que cada proyecto tenga su vocabulario.
- **Puertos, alias del punto intermedio y patch cords** modelados explícitamente; el patch cord no tiene origen/destino propios y se **vincula por número** a otra marquilla.
- **Historial** (`consulta`, máx. 10 por usuario) e **`import_job`** (cargas masivas y errores por fila).
- **Aislamiento por usuario:** claves foráneas compuestas (`usuario_id`, `id`) y, opcionalmente, *Row Level Security* de PostgreSQL.
- Evolución solo por migraciones Flyway (`V4+`); las migraciones `V1`–`V3` del prototipo se conservan como historia.

## Consecuencias
- (+) Agregar un formato o un proyecto no exige código nuevo.
- (+) La v2 (configuración de formatos desde la UI, multi-cliente, login) no obliga a rediseñar.
- (−) Más tablas y un parser genérico más sofisticado que el prototipo.
- (−) Hay que migrar el prototipo (`DEFAULT_PROJECT_ID`, tabla `cable` plana).
- **Nota:** las columnas exactas están en el diagrama draw.io aprobado, que debe guardarse en `docs/architecture/`.
