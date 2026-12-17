# ADR-003 — El inventario y las marquillas no se versionan

**Estado:** propuesto a partir de tu indicación de confidencialidad (2026-12-11) · confirmar los puntos de `.gitignore` y de logs

## Contexto
La lista de marquillas y su información (códigos, destinos, distribución) es confidencial y aún no está cargada en el sistema.

## Decisión
- Ningún dato real de marquillas entra al repositorio, a la documentación ni a las pruebas.
- El inventario real se carga **solo por importación** (Excel → BD), desde una ruta privada ajena al repo.
- `.gitignore` bloquea `private/`, `*.xlsx`, `*.xls` e `inventario*.csv`.
- Pruebas y semillas usan **códigos ficticios** (`ZX0234 QWE R56`, `DEMO …`).
- Los logs nunca registran el contenido completo de un inventario (solo el código consultado y el resultado).

## Consecuencias
- (+) Se puede compartir el código sin exponer datos.
- (−) Las pruebas de integración dependen de datos sintéticos.
- (!) El historial de Git anterior a este ADR contiene ejemplos con formato real; evaluar `git filter-repo` antes de publicar el repositorio.
