# Importación de marquillas desde Excel

Pantalla: **Marquillas → Importar Excel** (se llega desde el botón de lista de P01 o desde P04 → *Registrar marquilla*).

> El Excel real **no** se guarda en el repositorio (`.gitignore` bloquea `*.xlsx`; ver ADR-003). Solo se versiona la plantilla vacía `frontend/public/plantillas/plantilla_importacion.xlsx`.

## Formato del archivo
- Archivo `.xlsx` de hasta 10 MB y 20 000 filas de datos. Solo se lee la **primera hoja**.
- La primera fila no vacía es el **encabezado**. Los nombres se reconocen sin importar mayúsculas, tildes ni símbolos.

| Columna | Obligatoria | Contenido |
|---|---|---|
| `Marquilla` | **Sí** | Texto impreso en el cable |
| `Tipo de cable` | No | Código del catálogo (p. ej. `D`, `V`, `A`). Si falta, se toma del formato |
| `Medio` | No | Hasta 20 caracteres |
| `Longitud (m)` | No | Entre 0 y 9999,99 (coma o punto decimal) |
| `Origen` / `Destino` | No | Texto impreso de cada extremo |
| `Detalle origen` / `Detalle destino` | No | Nota de hasta 80 caracteres |

Otras columnas se ignoran.

## Qué hace con cada fila
1. **Normaliza** el texto (mayúsculas, espacios simples) y lo compara con los **formatos activos** del proyecto (tabla `formato_marquilla`, expresiones con grupos con nombre). El primero que coincide gana.
2. **Código:** el grupo `codigo` del formato si existe; si no, el texto completo. Con un formato, el tipo de cable sale de él si la fila no lo trae.
3. **Extremos:** se crean el 1 (origen) y el 2 (destino). Si `Origen` coincide con el *alias* de un puerto existente, el extremo queda **RESUELTO** y enlazado; si no, queda **PENDIENTE** con su texto. Los pendientes se completan después desde el formulario.
4. **Upsert:** si el código ya existe, se **completan** sus datos sin borrar lo que ya tenía (se puede reimportar sin duplicar).

## Resultado
Al terminar se muestra: filas leídas, **creadas**, **actualizadas** y **con error**, más la lista de filas rechazadas (fila de Excel, motivo y dato) y las advertencias — por ejemplo, cuántas marquillas no coincidieron con ningún formato. El detalle queda en las tablas `importacion` e `importacion_error`.

Una fila con error **no detiene** la carga; cada fila se guarda en su propia transacción.

## Limitaciones conocidas
- La resolución a **equipo, ubicación y puerto** a partir del texto de la marquilla (segmentos del formato) aún no se hace: solo por alias de puerto. Es parte de la fase R2 del roadmap.
- Si no hay formatos cargados en `formato_marquilla`, todas las filas se guardan con el texto completo como código (la consulta por escaneo igual las encuentra por texto completo o por su primer bloque).
