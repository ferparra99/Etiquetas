# Etiquetas / Cable Trace — Compact del proyecto

> **Fecha de corte:** 2026-12-11 · **Fuente:** repositorio `ferparra99/Etiquetas`, rama más avanzada `construccion/frontend-iconos` (commit `137ce1d`, 2026-11-29) + decisiones tomadas en las conversaciones del proyecto.
> **Confidencialidad:** este documento **no contiene la lista ni la información de las marquillas** (códigos, destinos, distribución de racks, cantidades). Esos datos se cargarán después y de forma confidencial (ver §7 y `adr/ADR-003`).
> **Actualización 2026-12-13 (REQ-010):** el esquema `V1__esquema_inicial` ya está integrado; hay formulario de alta/edición de marquillas (P06–P07) e importación de Excel; la persistencia pasó de JPA a JDBC. Lo hecho se marca con ✅ en las secciones 1, 3, 5 y 6. Detalle: `adr/ADR-004`, `manuals/IMPORTACION_EXCEL.md`.
> Documento hermano: [`ROADMAP_ALINEACION_Etiquetas.md`](ROADMAP_ALINEACION_Etiquetas.md) (hacia dónde va el proyecto).

---

## 1. Resumen ejecutivo

**Qué es:** PWA móvil (nombre visual *Cable Trace*) para fotografiar la marquilla de un cable en un estudio de grabación, leer su texto con OCR, corregirlo si hace falta y mostrar de dónde a dónde va el cable.

**Dónde estamos:** hay un **prototipo v0.2 funcional de punta a punta** (cámara → OCR → texto editable → búsqueda → resultado), pero sobre un **modelo de datos provisional** (una sola tabla plana). Lo que falta para la v1 real es, sobre todo, la parte de **datos**: formatos reales de marquilla, inventario, importación, edición e historial.

| Área | Semáforo | En una línea |
|---|---|---|
| Frontend (Angular, 7 pantallas) | 🟢 | Compila; P01–P05 del diseño de Figma + P06 listado/importación y P07 formulario (REQ-010). |
| OCR (PaddleOCR en servicio Python) | 🟢 | Decidido y funcionando; falta unificar las dos variantes del servicio. |
| Backend (módulos `scan`, `cable`, `label`, `location`, `inventory`, `project`) | 🟡 | Sobre `V1__esquema_inicial` con JDBC; SQL y lógica probados, pero **`mvn test` y el arranque de Spring no se han ejecutado** (sin Maven). |
| Modelo de datos real (multi-formato) | 🟡 | ✅ `V1__esquema_inicial` integrado y en uso. Falta resolver equipo/ubicación/puerto desde los segmentos del formato y la tabla de consultas. |
| Importación Excel / alta manual / edición / historial | 🟡 | ✅ Alta, edición e importación de Excel. Falta historial de escaneos y regenerar el código al editar. |
| CI, pruebas de integración y E2E | 🔴 | No iniciados. |
| Despliegue (VPS casero + HTTPS) | 🟡 | Decisiones de hardware y HTTPS abiertas. |

---

## 2. Arquitectura actual

```mermaid
flowchart LR
  U["📱 Celular · PWA Angular 19"] -->|"/api (nginx)"| B["Backend · Spring Boot 3.3 · Java 21<br/>hexagonal por módulos"]
  B -->|"puerto OcrEngine<br/>PaddleOcrHttpAdapter"| O["Servicio OCR<br/>FastAPI + PaddleOCR"]
  B -->|"puerto CableRepository<br/>JpaCableRepository"| P[("PostgreSQL 16<br/>Flyway")]
  B --> L["logs/etiquetas-AAAA-MM-DD.log<br/>(consola + archivo, 30 días)"]
  U -.->|"POST /api/client-logs"| B
```

**Regla de dependencias:** `api → application → domain ← infrastructure` (el dominio no usa Spring; las piezas se ensamblan en `*BeansConfig`).

**Módulos del backend hoy:** `scan` (OCR), `cable` (búsqueda), `shared` (logging, excepciones, constantes). *No existen todavía* `label`, `location`, `inventory`, `project` (previstos en el plan).

**Frontend:** Angular 19 standalone + signals; `core/` (api, camera, logging, lookup, navigation, ocr), `domain/`, `features/` (una carpeta por pantalla), `shared/`.

### Patrones implementados

| Patrón | Dónde |
|---|---|
| Adapter | `OcrEngine` ← `PaddleOcrHttpAdapter`; `CableRepository` ← `JdbcCableRepository`; `LabelReader` ← `ServerLabelReader` (front) |
| Strategy | `SimilarityStrategy` (`LevenshteinSimilarity`); resolución de icono por equipo (front) |
| Chain / Composite | `TextNormalizationChain` (mayúsculas → espacios) |
| Decorator vía AOP | `@LogFeature` + `FeatureLoggingAspect` (back) y `@LogFeature` (front) |
| Facade | `CableLookupFacade` (front) |
| Factory | `CableViewFactory` (front) |
| Observer | Signals de Angular (`LookupSessionStore`) |
| Repository, DTO, Mapper | `CableRepository`, `*Response`, `CableMapper`/`ScanResponseMapper` |

**Previstos y aún sin usar:** Factory/Strategy de parsers de formato, Builder del resultado, Template Method de importación, eventos de Spring para el historial, Facade de aplicación en el back.

---

## 3. Estado por fase del plan (Planning v1.4)

| Fase | Estado | Detalle |
|---|---|---|
| 0 · Base | 🟡 Parcial | ✅ repo, estructura, Docker Compose, PostgreSQL, Flyway, logging, `REQUESTS_LOG.md`. ❌ **CI (GitHub Actions)**. |
| 1 · Dominio y parser | ⛔ Reemplazada | El "formato único v1" quedó obsoleto: los formatos reales son varios y distintos. Se sustituye por el modelo multi-formato (ADR-002). |
| 2 · Inventario | 🟡 Parcial | ✅ esquema real, alta manual, edición, importación Excel, catálogos y alta de ubicaciones/equipos. ❌ resolución completa por segmentos del formato. |
| 3 · Búsqueda | 🟡 Parcial | ✅ exacta + candidatos parecidos. ❌ desglose por formato, historial. |
| 4 · Escaneo por foto | 🟢 Prototipo | Cámara trasera en vivo, captura recortada, OCR, texto editable, consultar (P01–P05). |
| 5 · Edición e historial | 🟡 Parcial | ✅ edición de marquillas (el código se cambia a mano y queda en `marquilla_historial`). ❌ regeneración automática del código; ❌ historial de 10 escaneos. |
| 6 · Cámara en vivo | 🟡 Parcial | La vista es en vivo, pero la captura es manual (sin detección continua). |
| 7 · Cierre v1 | 🔴 No iniciada | E2E, medición de precisión OCR, documentación final, demo. |

---

## 4. Decisiones tomadas

| ID | Decisión | Estado |
|---|---|---|
| D-01 | Producto: PWA para escanear la marquilla y ubicar la otra punta del cable; consulta sin login en v1. | Vigente |
| D-02 | Arquitectura **hexagonal por módulo**, POO estricta, interfaces primero, DI por constructor, DTO en los bordes, excepciones de dominio con un único `@RestControllerAdvice`. | Vigente |
| D-03 | Stack: **Java 21 + Spring Boot 3.3.5**, **Angular 19**, **PostgreSQL 16** (no Oracle), Flyway, Docker Compose, JUnit 5 + Mockito + AssertJ. Solo herramientas gratuitas. | Vigente |
| D-04 | **OCR = PaddleOCR** (PP-OCRv5 mobile, orientación de línea activada) como servicio FastAPI detrás del puerto `OcrEngine` (ADR-001). **Tesseract.js descartado** por menor precisión en pruebas. | Vigente (ADR-001 aún figura como "propuesta") |
| D-05 | La foto **no se guarda**: se procesa en memoria y se descarta. | Vigente |
| D-06 | Búsqueda sobre **conjunto cerrado**: normalizar → coincidencia exacta → si no hay, hasta 3 candidatos por similitud (Levenshtein, umbral 0,6). | Vigente (escala mal; ver §6) |
| D-07 | **Log por funcionalidad** con `@LogFeature` (inicio, fin, duración, error) en consola y en `logs/etiquetas-AAAA-MM-DD.log` (rotación diaria, 30 días); el frontend envía sus eventos a `POST /api/client-logs`. | Vigente |
| D-08 | **`docs/changelog/REQUESTS_LOG.md`** se actualiza siempre que haya solicitud o cambio de código; sin entrada y sin pruebas en verde no se cierra un cambio. | Vigente (incumplida en un commit; ver §6) |
| D-09 | UI definitiva: **dos flujos / cinco pantallas** (P01 escaneo, P02 resultado, P03 ingreso manual, P04 no registrada, P05 permiso de cámara), modo oscuro, mobile first, lienzo 709×1536; P02 **solo dibuja lo que la BD devolvió**. | Vigente |
| D-10 | P01 usa la **cámara trasera en vivo** con marca de encuadre (antes se planeó "foto primero"). Requiere HTTPS o `localhost`. | Vigente |
| D-11 | Los formatos reales de marquilla son **varias familias con estructura distinta**; la v1 de "un formato único" se descarta. Cada usuario/proyecto tendrá sus formatos definidos con **regex de grupos con nombre**. | Aprobado · no implementado |
| D-12 | **BD v5** (ADR-002): usuarios → proyectos → formatos → marquillas (una fila por cable) → extremos origen/destino; catálogos por proyecto; puertos; alias de punto intermedio; consultas (historial); `import_job`. Aislamiento por usuario con FK compuestas y RLS opcional. | Aprobado · no implementado |
| D-13 | Los **patch cords** también llevan marquilla y se escanean; no tienen origen/destino propios: se **vinculan por número** a otra marquilla. Las marquillas obsoletas se resuelven hacia su equivalente vigente. | Aprobado · no implementado |
| D-14 | El **inventario llega en Excel** y se importa a la BD propia; no hay Excel real todavía. **Nunca se versiona** (ADR-003). | Vigente |
| D-15 | Al editar origen o destino, **el código de la marquilla cambia**. Historial: **máximo 10 escaneos**. | Aprobado · no implementado |
| D-16 | Resultado amigable en bloques (Equipo / Inicio / Destino), en español. Idioma único: español. | Vigente |
| D-17 | **Render descartado** (REQ-006). Destino de despliegue: **VPS casero** con Docker Compose. | Vigente |
| D-18 | `paddlepaddle` **fijado en 3.2.2** (3.3.x tiene regresión de oneDNN en CPU); plan B `OCR_ENABLE_MKLDNN=false`. | Vigente |
| D-19 | Multi-cliente y login (Spring Security + JWT en el mismo backend), configuración de formatos desde la UI y resaltado sobre plano → **v2**. | Diferido |

---

## 5. ⚠️ Pasos NO ejecutados

1. ✅ *(esquema integrado — REQ-010; pendiente consultas y resolución por segmentos)* **Modelo de datos real (ADR-002):** migraciones Flyway `V4+` con usuarios, formatos, marquillas, extremos, catálogos, puertos, patch cords, alias, consultas, `import_job`. El diagrama draw.io aprobado **no está en el repo**.
2. **Parsers por familia de formato** (Strategy + Factory) con regex de grupos nombrados y pruebas parametrizadas.
3. ✅ *(hecho — REQ-010; falta probarla con un `.xlsx` real)* **Importación masiva de Excel** (Apache POI, Template Method, reporte de errores por fila) y **alta manual** de cables faltantes.
4. ✅ *(parcial — REQ-010)* **Catálogos**: lectura, alta de ubicaciones y equipos; falta administrar los valores de catálogo.
5. ✅ *(parcial — REQ-010)* **Edición** de marquillas hecha; falta la **regeneración automática del código**.
6. **Historial** de los últimos 10 escaneos.
7. **Búsqueda multi-formato** con desglose, patch cords vinculados y resultado amigable por familia.
8. **CI con GitHub Actions** (compilar + pruebas en cada push). No existe `.github/workflows/`.
9. **Pruebas de integración** (Testcontainers), de API (MockMvc) y **E2E** (Playwright).
10. **Medición de precisión del OCR** con marquillas reales y ajuste de *presets*.
11. **Prueba en celular real sobre HTTPS** (REQ-005 sigue "en curso").
12. **Compilar y correr las pruebas del backend** (REQ-002 sigue "en curso"; no se pudo en esta sesión).
13. **Detección continua** en cámara en vivo (hoy la captura es manual).
14. **Despliegue en el VPS casero**: HTTPS (necesario para la cámara), copias de seguridad, arranque automático.
15. Diagrama de base de datos y arquitectura en `docs/architecture/`.

---

## 6. 🔧 Pendientes por arreglar o mejorar

### Alta prioridad
| # | Pendiente | Detalle |
|---|---|---|
| A1 | **Backend sin verificar** | No se pudo compilar ni correr `mvn test` en la sesión de este compact (sin acceso a Maven Central). Hay 3 clases de prueba: `LevenshteinSimilarityTest`, `SearchCableServiceTest`, `ScanLabelServiceTest`. |
| A2 | ✅ ~~**Esquema provisional**~~ *(resuelto en REQ-010)* | `cable` es una tabla plana (`origin_location/detail`, `destination_location/detail`); `DEFAULT_PROJECT_ID = 1` está fijo en `ProjectConstants`. Sustituir por ADR-002. |
| A3 | **Búsqueda que no escala** *(sigue igual con el esquema nuevo)* | Sin coincidencia exacta, `SearchCableService` hace `findAll` y calcula Levenshtein en memoria. Con inventarios grandes: `pg_trgm` + índice, o candidatos por prefijo/trigramas en SQL. |
| A4 | **Seguridad básica** | `/api/scan` (hasta 10 MB) y `/api/client-logs` sin límite de frecuencia; Swagger expuesto sin perfil de producción; contraseñas por defecto (`etiquetas`) en `docker-compose.yml`; el contenedor del backend corre como root; puertos 8000/8081 publicados en todas las interfaces (en `compose.local.yml` sí van a `127.0.0.1`). |
| A5 | **Dos servicios OCR divergentes** | `ocr-service/` (PaddleOCR 3.x, PP-OCRv5, paddlepaddle 3.2.2) y `ocr-service-local/` (PaddleOCR 2.10, PP-OCRv4, `lang=en`), y `compose.local.yml` usa el segundo. Definir cuál es el canónico (¿el "local" es por el hardware limitado? — por confirmar) o unificar con una variable. Riesgo: precisión distinta entre entornos. |
| A6 | **Documentación desactualizada** | El *Planning v1.4* y la *Guía v1.0* del repo siguen describiendo el formato único v1, Tesseract.js y un esquema que ya no aplican. ADR-001 sigue "propuesta". → Archivar (`docs/archive/`) y regenerar a partir de este compact + roadmap. |

### Media prioridad
| # | Pendiente | Detalle |
|---|---|---|
| M1 | **Código duplicado/legacy en el frontend** | `features/scan/scan.component.*` (ruta antigua, ya sin enrutar), `core/api.service.ts` ↔ `core/api/api.service.ts`, `shared/constants.ts` ↔ `shared/constants/app.constants.ts`, `core/image.util.ts`, `styles.css` ↔ `styles.scss`, `nginx.conf` (el Dockerfile usa `nginx.conf.template`). Solo `scan.component.ts` referencia los duplicados; borrarlos y recompilar. |
| M2 | ✅ ~~**Contrato front/back desalineado**~~ *(resuelto: el back envía `medium`, `originType`, `destinationType`)* | El front espera `cable.medium` (opcional) y el back no lo envía. Resolver con el modelo v5. |
| M3 | **Cobertura de pruebas baja** | Back: 3 clases (sin controladores, sin repositorio, sin `ClientLogController`). Front: 6 archivos `spec` (Karma requiere Chrome; no se ejecutaron en esta sesión). Meta del plan: ≥ 80 % en `domain` y `application`. |
| M4 | **Dependencias del plan ausentes** | `pom.xml` no incluye Apache POI, Testcontainers, Bean Validation ni Actuator (el back no tiene *healthcheck* en Compose). Los mappers son clases estáticas (el plan decía MapStruct: decidir). |
| M5 | **REQUESTS_LOG** | El commit `137ce1d` (iconos y semilla) no tenía entrada → se registró retroactivamente como REQ-007. Los REQ-002, REQ-003 y REQ-005 siguen "en curso"; el orden del archivo no es cronológico. |
| M6 | **Ramas** | `main` solo tiene el README inicial y `develop` el `Init`; todo el trabajo vive en `construccion/frontend` y `construccion/frontend-iconos`. `prueba/vps/ejecucion` conserva los experimentos de Render (ya revertidos). |
| M7 | **PWA incompleta** | Hay manifiesto e iconos, pero **no hay service worker** (`@angular/service-worker` no está en `package.json`): sin modo sin conexión. |
| M8 | **Estructura del plan sin crear** | Faltan `shared/base`, `shared/util`, `shared/config`, `i18n`, `.github/`, `docs/architecture`, `docs/api`, `database/scripts`, `database/diagrams`. |

### Baja prioridad
- `database/sample-data/README.md` apunta a una "fase 3 del plan" que ya no existe.
- `ErrorType` solo tiene `INVALID_INPUT` y `DEPENDENCY_FAILURE`.
- Textos de interfaz fijos en plantillas (no hay `i18n`; aceptable con español único).
- El formato de línea de log del backend (`fecha | nivel | logger | mensaje`) no incluye el campo "funcionalidad" por separado como pedía el plan.
- `prefetch.py` descarga modelos durante el *build* de la imagen (requiere red al construir).

---

## 7. Datos confidenciales (política)

- La **lista de marquillas** y toda su información (códigos, destinos, distribución de racks, cantidades, clasificación de equipos) **no se versiona** ni se copia a documentos.
- Se cargará después por el flujo de **importación** (Excel → BD), desde una ruta privada fuera del repositorio.
- `.gitignore` bloquea `private/`, `*.xlsx`, `*.xls` e `inventario*.csv`.
- Los ejemplos de prueba usan **códigos ficticios** (`ZX0234 QWE R56`) y la semilla demo usa códigos `DEMO …` sin relación con el inventario real.
- ⚠️ **El historial de Git ya contiene** ejemplos con formato real en las migraciones `V2` (y en los `.xlsx` de ejemplo). Si el repositorio es público o se va a compartir, evaluar reescribir el historial (`git filter-repo`) antes de cargar datos reales.
- ⚠️ La migración `V2` de este paquete fue **reducida** (solo crea el proyecto demo): si ya la aplicaste en tu base local, Flyway reportará *checksum mismatch*. Solución en desarrollo: `docker compose down -v` y volver a levantar.

---

## 8. Repositorio y verificación

| Rama | Contenido |
|---|---|
| `main` | Solo el README inicial |
| `develop` | `Init` (estructura base) |
| `construccion/frontend` | Frontend Angular P01–P05 + limpieza de Render |
| **`construccion/frontend-iconos`** | **Lo anterior + iconos por equipo + semilla demo (la más avanzada)** |
| `prueba/vps/ejecucion` | Experimentos de despliegue (Render, ya revertidos) |

**Verificado en esta sesión (2026-12-11):** `npm ci` y `ng build` del frontend → ✅ compila (bundle inicial 266 kB / 76 kB transferidos).
**No verificado:** pruebas Karma (sin Chrome), backend (sin Maven), `docker compose`, cámara en celular.

**Arranque:**
```bash
cp .env.example .env          # y cambia POSTGRES_PASSWORD
docker compose up --build     # App :8080 · API/Swagger :8081 · OCR :8000
# desarrollo local ligero:
docker compose -f compose.local.yml up -d   # App en http://127.0.0.1:8081
```

---

## 9. Cumplimiento de los requisitos transversales

| Requisito | Estado |
|---|---|
| Vista estratégica y escalable | 🟡 Arquitectura lista; el modelo de datos aún no (ADR-002). |
| POO, clean code, clean architecture | 🟢 Hexagonal, interfaces, constructores, sin lógica en controladores. |
| Patrones de diseño | 🟢 7 aplicados; 5 más previstos (ver §2). |
| Distribución clara de archivos | 🟡 Clara por módulo; sobran duplicados en el front (M1). |
| Log de solicitudes y cambios | 🟡 Existe y se actualiza; tuvo un hueco (M5). |
| Log por funcionalidad en consola y archivo | 🟢 `@LogFeature` en back y front → `logs/`. |
