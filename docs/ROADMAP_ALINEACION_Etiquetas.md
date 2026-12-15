# Etiquetas / Cable Trace — Alineación a futuro (roadmap)

> **Fecha:** 2026-12-11 · Complementa a [`COMPACT_Etiquetas.md`](COMPACT_Etiquetas.md) (dónde estamos). Aquí: **hacia dónde vamos y en qué orden**.
> **Avance 2026-12-13 (REQ-010):** hechos ✅ los pasos 11, 12 y 13 (esquema V1, persistencia y proyecto activo), parte del 16–17 (parser por regex y factory), 23–24 (importación) y 26 (alta manual). Ver ADR-004.
> **Novedad 2026-12-11:** la sección 4 contiene el **paso a paso** (48 pasos) de los ajustes necesarios.
> No incluye datos de marquillas: el inventario se carga después, de forma confidencial (`adr/ADR-003`).

---

## 1. Norte estratégico

1. **Los formatos de marquilla son datos, no código.** Cada familia de formato se describe con una expresión regular de grupos con nombre y se registra por usuario/proyecto; el código solo sabe *interpretar* grupos.
2. **El inventario es un conjunto cerrado y confidencial.** El OCR propone, el inventario decide; nada del inventario vive en el repo.
3. **Cambiar una pieza no debe tocar las demás.** OCR, base de datos, lector de Excel y parser de formatos están detrás de puertos (interfaces).
4. **Cada funcionalidad nace con su log, su prueba y su entrada en `REQUESTS_LOG.md`.**
5. **Un vertical delgado siempre funcionando:** cada fase termina con algo demostrable en el celular.

## 2. Arquitectura objetivo

```mermaid
flowchart TB
  subgraph FE["Frontend · Angular PWA"]
    P01["P01 Escaneo"] --> P02["P02 Resultado"]
    P03["P03 Manual"] --> P02
    P01 --> P04["P04 No registrada"]
    P05["P05 Permiso cámara"] --> P01
    ED["Edición · Historial · Importación (nuevas)"]
  end
  subgraph BE["Backend · Spring Boot · hexagonal"]
    scan["scan"]
    label["label (parsers por formato)"]
    cable["cable (búsqueda)"]
    inventory["inventory (importación · alta · edición)"]
    location["location (catálogos)"]
    project["project (usuario · proyecto · formatos)"]
    shared["shared (logging · excepciones)"]
  end
  FE -->|REST| BE
  scan -->|OcrEngine| OCR["Servicio OCR · PaddleOCR"]
  inventory -->|InventoryReader| XLS["Excel · Apache POI"]
  cable & inventory & location & project --> DB[("PostgreSQL · Flyway")]
```

**Flujo de una consulta objetivo:** imagen → `scan` (OCR) → texto editable → `label` (normaliza y elige el formato con Factory/Strategy) → `cable` (busca en el inventario del proyecto) → resultado por familia (+ patch cords vinculados) → `scan_history` por evento.

### Modelo de datos objetivo (principios de ADR-002)

```mermaid
erDiagram
  USUARIO ||--o{ PROYECTO : posee
  PROYECTO ||--o{ FORMATO : define
  PROYECTO ||--o{ CATALOGO : contiene
  PROYECTO ||--o{ MARQUILLA : inventaria
  FORMATO ||--o{ MARQUILLA : "interpreta"
  MARQUILLA ||--|{ EXTREMO : "origen y destino"
  MARQUILLA ||--o{ MARQUILLA : "patch cord se vincula a"
  USUARIO ||--o{ CONSULTA : "historial (máx. 10)"
  USUARIO ||--o{ IMPORT_JOB : ejecuta
```
*Las columnas exactas salen del diagrama draw.io aprobado; súbelo a `docs/architecture/` (pendiente).*

---

## 3. Fases propuestas

```mermaid
flowchart LR
  R0["R0 Estabilizar"] --> R1["R1 Datos v5"] --> R2["R2 Formatos"] --> R3["R3 Importación"] --> R4["R4 Búsqueda v1"] --> R5["R5 Edición e historial"] --> R6["R6 Campo"] --> R7["R7 Cierre v1"] --> V2["v2.0"]
```

| Fase | Objetivo | Entregables | Criterio de cierre | Patrones |
|---|---|---|---|---|
| **R0 · Estabilizar** | Dejar el prototipo limpio y verificable | Compilar y correr `mvn test`; borrar el legado del front (COMPACT M1); unificar o documentar los dos servicios OCR (A5); CI en GitHub Actions; archivar planning/guía viejos; cerrar REQ-002/003/005; ramas `develop` ← `construccion/*` | CI en verde en cada push; repo sin duplicados | — |
| **R1 · Datos v5** | Base escalable multi-formato | Migraciones `V4+` (ADR-002); entidades JPA y puertos por módulo; `project_id`/usuario en todo; eliminar `DEFAULT_PROJECT_ID`; pruebas con Testcontainers | Esquema aplicado desde cero y cubierto por pruebas de integración | Repository, Builder |
| **R2 · Formatos** | Interpretar cualquier familia | `label`: `LabelParser` por familia + `LabelParserFactory`; formatos como filas con regex de grupos con nombre; normalización de confusiones OCR (O/0, I/1, S/5) por reglas del formato; pruebas parametrizadas | Cada familia aprobada se interpreta con casos felices y de borde | Strategy, Factory, Chain |
| **R3 · Importación** | Cargar el inventario real sin versionarlo | `InventoryReader` (Apache POI), flujo leer → validar → guardar → reportar, `import_job` con errores por fila, alta manual de faltantes; plantilla de importación; ruta privada | Excel de prueba (ficticio) importado con reporte; el real, solo en tu máquina/servidor | Template Method, Adapter |
| **R4 · Búsqueda v1** | Resultado correcto por familia | Caso de uso de búsqueda por formato; desglose amigable (Equipo / Inicio / Destino); patch cords vinculados por número; marquillas obsoletas → vigente; candidatos con `pg_trgm` | P02 correcto para cada familia; búsqueda < 200 ms con inventario completo | Strategy, Facade, Builder |
| **R5 · Edición e historial** | Soportar redistribuciones | `UpdateCableUseCase` con **regeneración del código**; historial de 10 escaneos (evento de Spring tras cada consulta); pantallas P06 edición / P07 historial | Editar un destino cambia la marquilla y queda registrado | Observer, Facade |
| **R6 · Campo** | Que funcione en el estudio | HTTPS en el VPS (cámara); detección continua en cámara en vivo; service worker; medición de precisión con marquillas reales y ajuste de *presets* | ≥ 95 % de lecturas correctas tras corrección mínima (meta a validar contigo) | Adapter |
| **R7 · Cierre v1** | Primera versión completa | E2E Playwright (escanear → editar → buscar), seguridad básica, copias de seguridad, documentación, demo | Checklist v1 completo | — |
| **v2.0+** | Escalar | Formatos configurables desde la UI, multi-cliente completo, login/roles (Spring Security + JWT), plano con resaltado, generación e impresión de marquillas, reportes | — | Strategy |

> R1 y R2 pueden solaparse; R3 depende de R1; R4 de R2 y R3. Las fases R0–R2 no requieren los datos confidenciales.

---

## 4. Paso a paso de los ajustes

**Cómo usar esta sección:** ejecuta los pasos en orden dentro de cada fase. Cada paso es un cambio pequeño y revisable: **rama → código + prueba + `@LogFeature` → entrada en `REQUESTS_LOG.md` → commit → CI en verde**. Tamaño: **S** ≈ horas · **M** ≈ 1–2 días · **L** ≈ varios días.
Trazabilidad: la columna *Resuelve* apunta a los pendientes del [`COMPACT`](COMPACT_Etiquetas.md) (A = alta, M = media, "Paso no ejecutado" = §5 del compact).

### Fase R0 · Estabilizar el prototipo (sin datos confidenciales)

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 1 | Ordenar ramas: fusionar `construccion/frontend-iconos` en `develop`; trabajar cada paso en `feature/<fase>-<tema>` | `git checkout develop && git merge --no-ff origin/construccion/frontend-iconos` | `develop` contiene el frontend y los iconos | S | M6 |
| 2 | Aplicar el paquete saneado (docs, `.gitignore`, `V2` reducida, pruebas con códigos ficticios) | Copiar sobre el repo; commit `docs: compact y roadmap (REQ-008)` | `git status` sin `.xlsx`; si hay error de checksum de Flyway: `docker compose down -v` | S | ADR-003 |
| 3 | **Compilar y probar el backend** (nunca se ha hecho) | `cd backend && mvn -B verify` | 3 clases de prueba en verde; corregir lo que falle; cerrar REQ-002 | M | A1, Paso 12 |
| 4 | **Probar el frontend** | `cd frontend && npm ci && npm test -- --watch=false --browsers=ChromeHeadlessCI` | 6 specs en verde (el navegador `ChromeHeadlessCI` ya está definido en `karma.conf.js`); cerrar REQ-005 en lo que respecta a pruebas | S | M3 |
| 5 | **Borrar el legado del frontend**: `features/scan/scan.component.*`, `core/api.service.ts`, `core/image.util.ts`, `shared/constants.ts`, `styles.css`, `nginx.conf` | `git rm …` → `npm run build` | Build igual de verde; ningún `import` roto | S | M1 |
| 6 | **Unificar el servicio OCR**: elegir uno como canónico (propuesta: `ocr-service` con PP-OCRv5 y `OCR_ENABLE_MKLDNN=false` como plan B); si el equipo lo exige, conservar el otro solo como *override* de Compose; probar ambos con **las mismas fotos** y comparar | `docker-compose.yml`, `compose.local.yml`, `ocr-service*/`; actualizar ADR-001 a **aceptada** | Una sola tabla comparativa (aciertos / ms por lectura) y una decisión escrita | M | A5 |
| 7 | **Seguridad básica**: `.env` obligatorio (quitar contraseñas por defecto); puertos 8000/8081 a `127.0.0.1`; `USER` no-root en `backend/Dockerfile`; desactivar Swagger en producción (`springdoc.api-docs.enabled=false` por perfil); `limit_req` y `client_max_body_size` en nginx para `/api/scan` y `/api/client-logs`; Actuator + *healthcheck* del backend | `docker-compose.yml`, `backend/Dockerfile`, `application.yml`, `nginx.conf.template`, `pom.xml` | `docker compose up` sin `.env` falla con mensaje claro; `/swagger-ui.html` responde 404 en prod | M | A4, M4 |
| 8 | **CI**: workflow con dos trabajos (backend Java 21 + `mvn verify`; frontend Node 22 + `npm ci` + build + test) en cada *push* y *pull request*; proteger `develop` y `main` | `.github/workflows/ci.yml` | Insignia verde en el README | M | Paso 8 del compact |
| 9 | **Documentación viva**: archivar Planning v1.4 y Guía v1.0 en `docs/archive/` con aviso de obsoletos; guardar el diagrama draw.io en `docs/architecture/`; cerrar REQ-003; ordenar el log cronológicamente | `docs/` | `docs/README.md` enlaza solo documentos vigentes | S | A6, M5, M8, Paso 15 |

**Cierre de R0:** CI en verde, repo sin duplicados, una sola variante de OCR, seguridad mínima activa.

### Fase R1 · Modelo de datos v5

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 10 | **Congelar el modelo**: pasar el diagrama draw.io aprobado a `docs/architecture/modelo-datos-v5.md` (tablas, columnas, claves, índices) y marcar ADR-002 como **implementándose** | `docs/architecture/` | Revisión tuya antes de escribir SQL | S | Paso 1 |
| 11 ✅ | **Migraciones Flyway** nuevas, una por bloque: `V4` usuario y proyecto · `V5` catálogos (equipo, tipo de cable, zona, ubicación) · `V6` formato · `V7` marquilla, extremo y puertos · `V8` patch cords y alias · `V9` consulta e `import_job`. FK compuestas por usuario; RLS opcional | `backend/src/main/resources/db/migration/` | `docker compose down -v && up` aplica todo desde cero sin errores | L | A2, Paso 1 |
| 12 ✅ | **Adaptar la persistencia sin romper el contrato**: nuevas entidades JPA y repositorios por módulo, y que `JdbcCableRepository` siga cumpliendo el puerto `CableRepository` sobre el esquema nuevo | `location/`, `project/`, `inventory/`, `cable/infrastructure/persistence` | Las pruebas de `SearchCableService` siguen verdes sin tocarlas | L | A2 |
| 13 ✅ | **Quitar `DEFAULT_PROJECT_ID`**: puerto `ProjectContext` que resuelve el proyecto activo (en v1, por configuración `app.default-project`) | `shared/constants/ProjectConstants.java`, nuevo puerto en `project/domain/port` | Ninguna referencia a la constante; una prueba con dos proyectos aislados | M | A2 |
| 14 | **Pruebas de integración**: Testcontainers (PostgreSQL 16), clase base reutilizable; probar migraciones, aislamiento por usuario y repositorios | `pom.xml`, `backend/src/test/.../integration` | `mvn verify` con Docker corre las pruebas de integración | M | M3, M4, Paso 9 |
| 15 | Retirar la tabla plana `cable` del prototipo (migración `V10`) cuando R4 ya no la use | `db/migration` | Ninguna consulta la referencia | S | A2 |

### Fase R2 · Formatos de marquilla

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 16 ◐ | **Dominio `label`**: `LabelFormat` (id, nombre, regex con grupos con nombre), `ParsedLabel` (valores por grupo), puerto `LabelParser` | `label/domain/{model,port}` | Clases inmutables con validación en el constructor | M | Paso 2 |
| 17 ◐ | **Parser genérico** `RegexLabelParser` + **`LabelParserFactory`** que elige el formato que coincide (Strategy + Factory, sin `if/else` por tipo) | `label/domain/service` | Prueba: texto de la familia A → parser A, de la B → parser B, desconocido → vacío | M | Paso 2 |
| 18 | **Normalización de confusiones del OCR por segmento** (O↔0, I↔1, S↔5 solo donde el grupo espera dígitos o letras) como nuevo eslabón de `TextNormalizationChain` | `cable/domain/service` → mover a `label` | Prueba parametrizada con confusiones típicas | M | Paso 2 |
| 19 | **Pruebas parametrizadas** por familia con **códigos ficticios** (casos felices, de borde y de error) | `label/…/test` | ≥ 80 % de cobertura en `label.domain` | M | M3 |
| 20 | **Cargar los formatos** como filas de la tabla `formato` mediante una migración o un archivo de configuración **privado** (no versionado) | `private/` o importación | Al arrancar, el sistema lista los formatos activos en el log | M | Paso 2, ADR-003 |
| 21 | **Integrar el parser en la búsqueda**: `SearchCableService` interpreta, normaliza, busca por clave estructurada y deja los candidatos como respaldo | `cable/application/usecase` | Pruebas con Mockito sobre los puertos; `@LogFeature("cable.search")` intacto | M | Paso 7 |

### Fase R3 · Importación del inventario (datos reales solo en tu equipo)

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 22 | **Definir la plantilla de importación** con tu Excel real (en privado): columnas ↔ campos del modelo; en el repo solo una plantilla **vacía o ficticia** | `docs/` (plantilla vacía) | Tú validas la correspondencia columna a columna | S | Paso 3 |
| 23 ✅ | **Puerto `InventoryReader`** + `PoiInventoryReader` (Apache POI) y **Template Method** `AbstractImportUseCase` (leer → validar → guardar → reportar) | `inventory/{domain,infrastructure}`, `pom.xml` | Importa un Excel ficticio de ejemplo | L | Paso 3, M4 |
| 24 ◐ | **Validación por fila** usando los parsers de R2; duplicados; errores con número de fila; registro en `import_job` | `inventory/application` | Excel con filas malas → reporte con el motivo de cada una; las buenas se guardan | M | Paso 3 |
| 25 | **Endpoint** `POST /api/imports` (multipart, tamaño limitado) y modo de importación **desde ruta privada** por línea de comandos o perfil | `inventory/api`, `shared/config` | El archivo real nunca queda en el repo; el log solo cuenta filas, no contenido | M | Paso 3, ADR-003 |
| 26 ✅ | **Alta manual** de cables faltantes: `CreateCableUseCase` + endpoint + pantalla del frontend | `inventory/`, `frontend/features/` | Se crea un cable y aparece en la búsqueda | M | Paso 3 |
| 27 | **Catálogos**: lectura y alta de equipo, tipo de cable, zona y ubicación | `location/` | Los desplegables de alta manual salen de los catálogos | M | Paso 4 |
| 28 | **Importar el inventario real** en tu equipo y revisar el reporte de errores | Local, ruta privada | Informe de filas rechazadas revisado por ti | M | — |

### Fase R4 · Búsqueda v1 y resultado por familia

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 29 | **Resultado estructurado**: `CableLocationResult` con *Builder* (equipo, inicio, destino, puerto/posición) y texto amigable | `cable/domain/model`, `cable/application/dto` | Pruebas por familia sobre el texto final | M | Paso 7 |
| 30 | **Patch cords**: resolver el vínculo por número hacia la marquilla relacionada; **marquillas obsoletas** → su equivalente vigente | `cable/application` | Escanear un patch cord muestra también el cable vinculado | M | D-13 |
| 31 | **`pg_trgm`**: extensión + índice GIN y consulta por similitud en SQL; eliminar `findAll` + Levenshtein en memoria | nueva migración, `JdbcCableRepository` | Con inventario completo la búsqueda responde en < 200 ms (medir) | M | A3 |
| 32 | **Alinear el contrato con el frontend**: DTO con `medium` (si el modelo lo define), `cable.model.ts`, `CableViewFactory` y P02 por familia | `frontend/domain`, `features/result` | P02 correcto para cada familia; specs actualizados | M | M2 |

### Fase R5 · Edición e historial

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 33 | **`UpdateCableUseCase`**: editar origen o destino y **regenerar el código** (formateador inverso del parser) | `inventory/application` | Prueba de ida y vuelta: interpretar → formatear → interpretar da lo mismo | L | Paso 5 |
| 34 | **Historial de 10 escaneos**: evento de Spring al completar una consulta, listener que guarda y purga al pasar de 10 | `scan/` + `shared/` | Prueba: el escaneo 11 elimina el más antiguo | M | Paso 6 |
| 35 | **Pantallas P06 (edición) y P07 (historial)** con el diseño de Cable Trace | `frontend/features/` | Flujo completo editar → buscar con el código nuevo | L | Pasos 5, 6 |

### Fase R6 · Campo: HTTPS, despliegue y precisión

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 36 | **Cerrar decisiones de hardware** del servidor: SSD, RAM, UPS, modo sin pantalla, cifrado de disco y destino de copias | Equipo Linux propio | Decisiones anotadas en el log | S | Paso 14 |
| 37 | **HTTPS para la cámara**: proxy inverso con certificado (Caddy) y/o red privada (Tailscale) | `docker/` o Compose de producción | La cámara abre desde el celular fuera de `localhost` | M | Paso 11 |
| 38 | **Compose de producción**: `restart: unless-stopped`, límites de memoria, volúmenes, arranque automático al encender | `docker-compose.prod.yml` | Reiniciar el servidor y la app vuelve sola | M | Paso 14 |
| 39 | **Copias de seguridad**: `pg_dump` programado y restauración probada | `scripts/` | Restaurar en una base vacía y consultar | M | Paso 14 |
| 40 | **Medir la precisión del OCR** con marquillas reales (conjunto de fotos **privado**), registrar aciertos y tiempo, y ajustar los *presets* `OCR_*` | `scripts/` (sin datos), resultados agregados en `docs/` | Tabla de precisión antes/después; acordar la meta | M | Paso 10 |
| 41 | **Prueba en celular real** sobre HTTPS en el estudio | Campo | Lista de fallos observados convertida en tareas | M | Paso 11 |
| 42 | **Detección continua** en la cámara en vivo (confirmar lectura estable antes de consultar) | `frontend/core/camera`, `core/ocr` | Lectura automática sin pulsar el botón en buenas condiciones | L | Paso 13 |
| 43 | **Service worker** (`@angular/service-worker`) para instalación y caché de recursos | `frontend/` | Lighthouse PWA instalable | M | M7 |

### Fase R7 · Cierre de la v1

| # | Acción | Dónde / comando | Verificación | Tam. | Resuelve |
|---|---|---|---|---|---|
| 44 | **E2E con Playwright**: escanear (imagen de prueba) → editar texto → buscar → ver resultado | `frontend/e2e` o carpeta `e2e/` | Corre en CI | L | Paso 9 |
| 45 | **Puerta de cobertura** (JaCoCo) ≥ 80 % en `domain` y `application` y fallo de CI si baja | `pom.xml`, workflow | CI roja si la cobertura cae | S | M3 |
| 46 | **Revisión final de seguridad y logs**: revisar que ningún log contenga inventario, probar límites y permisos | Todo el repo | Checklist firmado en `docs/` | S | A4 |
| 47 | **Documentación final**: README, manual de uso, manual de importación, API (Swagger), diagrama de arquitectura | `docs/manuals`, `docs/api` | Una persona nueva levanta el sistema con solo los docs | M | M8 |
| 48 | **Demo y versión**: demo en el estudio, etiqueta `v1.0.0`, entrada de cierre en `REQUESTS_LOG.md` | Git | `git tag v1.0.0` con CI en verde | S | — |

> Las numeraciones "Paso N" de la última columna son los 15 puntos de **§5 · Pasos NO ejecutados** del compact.

### Ruta crítica y paralelismo

```mermaid
flowchart LR
  A["Pasos 1–9<br/>R0"] --> B["10–15<br/>R1 datos"]
  B --> C["16–21<br/>R2 formatos"]
  B --> D["22–28<br/>R3 importación"]
  C --> D
  C --> E["29–32<br/>R4 búsqueda"]
  D --> E
  E --> F["33–35<br/>R5 edición"]
  A --> G["36–39<br/>R6 infraestructura"]
  E --> H["40–43<br/>R6 campo"]
  F --> I["44–48<br/>R7 cierre"]
  G --> I
  H --> I
```

Se pueden hacer **en paralelo** (sin depender de datos reales): R0 completo, R1, R2, y la infraestructura de R6 (36–39). Los pasos que **sí requieren tus datos confidenciales** son 20, 22, 25, 28 y 40; hazlos siempre en tu equipo.

## 5. Reglas de trabajo para cada cambio (definición de "terminado")

1. Interfaz/puerto primero; implementación después; inyección por constructor.
2. `@LogFeature("nombre")` en cada caso de uso nuevo (back y front) → consola **y** archivo en `logs/`.
3. Pruebas unitarias (JUnit 5 + Mockito) con dependencias simuladas por interfaz; objetivo ≥ 80 % en `domain` y `application`.
4. Sin números ni textos mágicos (`shared/constants`).
5. Entrada en `docs/changelog/REQUESTS_LOG.md` **en el mismo commit** (formato `REQ-NNN`).
6. Nada confidencial en el repo: datos reales solo por importación.
7. Commits convencionales (`feat`, `fix`, `refactor`, `docs`, `chore`) y flujo `feature → develop → main`.

## 6. Infraestructura y despliegue

- Destino: **VPS casero** (equipo Linux propio) con Docker Compose; Render descartado.
- **HTTPS es obligatorio** para la cámara en el celular: resolver con un proxy inverso con certificado (p. ej. Caddy) y/o red privada (p. ej. Tailscale).
- Decisiones **abiertas** del equipo: compra de SSD/RAM/UPS, modo sin pantalla (*headless*) o escritorio, cifrado de disco (frase de paso o archivo de clave) y destino de las copias de seguridad.
- OCR en CPU y con poca memoria: mantener los *presets* por variables de entorno y el plan B de oneDNN.

## 7. Riesgos

| Riesgo | Mitigación |
|---|---|
| Precisión del OCR con poca luz, brillo o marquilla curva | Guía de encuadre, texto editable, candidatos del inventario, motor intercambiable |
| Formatos que cambian o se suman | Formatos como datos (ADR-002), no como código |
| Inventario de tamaño desconocido | Índices por proyecto y código, `pg_trgm`, paginación |
| Fuga de datos confidenciales | ADR-003, `.gitignore`, importación privada, revisar historial de Git |
| Hardware doméstico limitado | Límites de memoria en Compose, modelos *mobile*, copias de seguridad |
| Dos variantes del servicio OCR | Unificar en R0 |

## 8. Decisiones por tomar

1. ¿Cuál servicio OCR es el canónico (`ocr-service` v3/PP-OCRv5 o `ocr-service-local` v2/PP-OCRv4)?
2. ¿MapStruct o mappers manuales?
3. ¿Se reescribe el historial de Git antes de cargar datos reales (¿el repo es público?)?
4. ¿Qué estrategia de HTTPS en el VPS (Caddy, Tailscale, túnel)?
5. ¿Formato de la plantilla de importación definitiva (cuando exista el Excel real)?
6. ¿Meta de precisión del OCR aceptable para dar la v1 por buena?
