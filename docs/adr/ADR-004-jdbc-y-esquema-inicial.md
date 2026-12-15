# ADR-004 — Esquema `V1__esquema_inicial` y persistencia con Spring JDBC

**Estado:** aceptado (implementado el 2026-12-13, REQ-010)

## Contexto
ADR-002 definió el modelo multi-formato; el esquema se materializó en `V1__esquema_inicial.sql` (16 tablas, claves foráneas compuestas por proyecto, índices parciales y por expresión). El prototipo usaba JPA sobre una tabla plana (`cable`), incompatible con ese esquema.

## Decisión
- `V1__esquema_inicial.sql` pasa a ser la migración **V1** de Flyway, sin modificar. Las migraciones del prototipo (V1–V3) se retiran. `V2__catalogos_base_demo.sql` crea el «Proyecto demo» y el vocabulario base (catálogos).
- La persistencia pasa de **JPA a Spring JDBC** (`NamedParameterJdbcTemplate`): las claves compuestas, `ON CONFLICT`, índices por expresión y consultas con varios `LEFT JOIN` se expresan mejor en SQL y se pueden probar contra PostgreSQL real. Los puertos (`CableRepository`, `MarquillaRepository`…) no cambian de naturaleza: solo cambia el adaptador.
- El **proyecto activo** se resuelve por nombre (`etiquetas.proyecto.nombre` / `ETIQUETAS_PROYECTO`) detrás del puerto `ProjectContext`; reemplaza a `DEFAULT_PROJECT_ID`.
- Lenguaje: los módulos que modelan el inventario (`inventory`, `location`) usan el vocabulario del esquema en español (`Marquilla`, `Extremo`, `Equipo`, `Puerto`, `Ubicacion`) también en su JSON; `cable`, `scan` y `label` conservan sus nombres técnicos en inglés.
- La importación sigue Template Method (`AbstractImportUseCase`) y reutiliza el caso de uso del formulario para cada fila.

## Consecuencias
- (+) El formulario, la importación y la consulta por escaneo comparten el mismo esquema y las mismas reglas.
- (+) 43 sentencias SQL verificadas contra PostgreSQL 16 en el desarrollo de este cambio.
- (−) Sin JPA hay que mantener el SQL a mano y mapear filas manualmente.
- (−) Quien ya tenía la base del prototipo debe recrearla (`docker compose down -v`): V1 cambió por completo.
- Pendiente: el código de la marquilla **no se regenera** al cambiar origen/destino (decisión D-15 del compact); requiere el formateador inverso del parser (fase R5).
