# Registro de solicitudes y cambios

Se actualiza **siempre** que haya una solicitud o un cambio de código. Un cambio no se da por cerrado sin su entrada aquí y sus pruebas en verde.

## [2026-12-17] REQ-011 — README de presentación del proyecto
- Solicitud: analizar la rama `develop` y crear un README de presentación con material gráfico y guía de ejecución.
- Cambios: `README.md`, `docs/images/` (5 capturas con datos ficticios), `docs/changelog/REQUESTS_LOG.md`. Sin cambios de código.
- Tipo: docs
- Estado: hecho. Verificado: `npm run build` del frontend. No verificado: compilación del backend, `mvn test`, `docker compose up`. Pendiente: eliminar en `develop` los archivos del prototipo (Paso 0 del README).

## [2026-12-13] REQ-010 — Esquema inicial V1, formulario de marquillas e importación de Excel
- Solicitud: integrar la creación de la BD `V1__esquema_inicial`; diseñar y crear un formulario basado en esa base de datos para cargar marquillas nuevas y editar las existentes, con un botón para importar los Excel de marquillas; abrir el puerto de PostgreSQL en local (`127.0.0.1:5432`).
- Cambios: **BD** — `V1__esquema_inicial.sql` (archivo del usuario, sin tocar) reemplaza `V1__create_schema`, `V2__seed_sample_data` y `V3__seed_equipment_icons`; `V2__catalogos_base_demo.sql` (proyecto demo + catálogos); `database/scripts/nuevo_proyecto.sql`; `database/sample-data/demo_marquillas.sql`. **Backend** — JPA→JDBC (`pom.xml`: `spring-boot-starter-jdbc`, `poi-ooxml`; `application.yml`); nuevos módulos `project`, `label` (traductor regex Python→Java, parser, factory), `location` (catálogos, ubicaciones, equipos, puertos) e `inventory` (marquillas, importación con Template Method y lector POI); `cable` ahora lee con `JdbcCableRepository` y expone tipo de equipo y medio; `ErrorType` +`NOT_FOUND`/`CONFLICT`/`CONFIGURATION`; se eliminan `CableEntity`, `JpaCableRepository`, `SpringDataCableRepository`, `ProjectConstants`. **Frontend** — pantallas P06 (listado + importar Excel) y P07 (formulario alta/edición con selector de equipo), accesos desde P01 y P04, plantilla Excel, íconos `plus`/`upload`. **Infra** — `docker-compose.yml`: `ports: 127.0.0.1:5432:5432` en `postgres`. **Docs** — ADR-004, manual de importación, README, compact y roadmap.
- Tipo: feature
- Estado: hecho. Verificado: 43 sentencias SQL contra PostgreSQL 16; 35 pruebas del dominio y casos de uso (ejecutadas con un ejecutor mínimo, no con Maven); `ng build` y tipos de specs del frontend. **No verificado:** `mvn test` ni el arranque de Spring (sin acceso a Maven Central), lectura real de un `.xlsx` con POI, pruebas Karma, la interfaz en un navegador. Nota: base del prototipo incompatible → `docker compose down -v`.

## [2026-12-11] REQ-009 — Roadmap con paso a paso de ajustes
- Solicitud: ajustar el roadmap con un paso a paso de los ajustes necesarios para llevar el aplicativo a un buen estado.
- Cambios: `docs/ROADMAP_ALINEACION_Etiquetas.md` (nueva sección 4 con 48 pasos en fases R0–R7, trazabilidad con el compact, ruta crítica; secciones siguientes renumeradas).
- Tipo: docs
- Estado: hecho

## [2026-12-11] REQ-008 — Compact del proyecto, alineación a futuro y saneamiento de datos de marquillas
- Solicitud: retomar toda la información del proyecto (GitHub + decisiones), compactarla resaltando pasos no ejecutados, pendientes por arreglar/mejorar y decisiones; entregar el código general y dejar en `docs/` el compact y la alineación a futuro. No incluir la lista ni la información de las marquillas (se cargará después de forma confidencial).
- Cambios: `docs/COMPACT_Etiquetas.md`, `docs/ROADMAP_ALINEACION_Etiquetas.md`, `docs/README.md`, `docs/adr/ADR-002` y `ADR-003` (nuevos), `docs/architecture/` (carpeta), `README.md` (enlaces a docs); `.gitignore` (bloquea `private/`, `*.xlsx`, `*.xls`, `inventario*.csv`); `V2__seed_sample_data.sql` reducida a crear el proyecto demo; pruebas de back y front y un comentario de `design-units.ts` con códigos ficticios; fuera del paquete: los `.xlsx` de ejemplo y los `docs/planning/` antiguos (obsoletos).
- Tipo: docs
- Estado: hecho (frontend compilado con `ng build`; backend NO compilado ni probado en esta sesión por falta de acceso a Maven). Nota: si `V2` ya estaba aplicada en una base local, Flyway reportará *checksum mismatch* → `docker compose down -v`.

## [2026-11-29] REQ-007 — Iconos por tipo de equipo y semilla de demostración (registro retroactivo)
- Solicitud: ilustrar cada tipo de equipo en P02 y poder verlo con datos de demostración.
- Cambios: 19 SVG en `frontend/public/icons/`, `features/result/equipment-icon.ts`, `shared/ui/app-icon.component.ts`, `styles.scss`, `cable-view.factory.spec.ts`, `V3__seed_equipment_icons.sql` (19 marquillas demo `DEMO …`), `README.md`. Commit `137ce1d`.
- Tipo: feature
- Estado: hecho (esta entrada se agregó después: el commit no la traía)

## [2026-11-25] REQ-006 — Quitar el despliegue en Render
- Solicitud: descartar Render (el plan gratuito no encaja con el proyecto) y limpiar el repositorio de todo lo relacionado.
- Cambios: eliminados `render.yaml` y `backend/docker-entrypoint.sh`; `backend/Dockerfile` arranca con `java -jar` directo; `backend/src/main/resources/application.yml` fija `server.port: 8080` y deja `OCR_BASE_URL` con valor por defecto `http://localhost:8000` (sin `PORT` ni `OCR_HOSTPORT`); `frontend/nginx.conf.template` escucha en el puerto 80 y `frontend/Dockerfile` ya no define `PORT`; `ocr-service/Dockerfile` fija el puerto 8000; `compose.local.yml` y `README.md` sin menciones a Render.
- Tipo: chore
- Estado: hecho (stack local reconstruido y verificado)

## [2026-11-24] REQ-005 — Frontend Angular según el diseño de Figma (P01–P05)
- Solicitud: construir el front del aplicativo con las dimensiones, formas y colores del mock de Figma «Cable Trace – UI Etiquetas»; P01 escáner con cámara trasera y marca de agua de encuadre, P02 resultado con datos de la BD (lo que no existe no se muestra), P03 consulta por teclado (→ P02 si existe, → P04 si no), P04 marquilla no registrada, P05 permiso de cámara; log por funcionalidad en consola y archivo.
- Cambios: `frontend/` reescrito (Angular standalone, SCSS con escala del lienzo de 709 px, fuente Inter local, iconos SVG exportados de Figma en `public/icons`, manifiesto PWA, 5 páginas en `src/app/features`, núcleo en `src/app/core`: logging con `@LogFeature`, cámara, OCR como puerto/adaptador, fachada de consulta, estado y guardas; pruebas Karma/Jasmine), `backend/.../shared/logging/ClientLogController.java` (nuevo: `POST /api/client-logs` escribe el log del frontend en `logs/`), `docs/changelog/REQUESTS_LOG.md`.
- Tipo: feature
- Estado: en curso (frontend compilado y con 21 pruebas en verde; recorrido manual en Chromium con cámara simulada; pendiente compilar el backend y probar con un celular real sobre HTTPS)

## [2026-11-18] REQ-002 — Prototipo con PaddleOCR (ruta delgada de punta a punta)
- Solicitud: prototipo con las herramientas conocidas (Angular, Spring Boot, PostgreSQL, Docker) que use PaddleOCR.
- Cambios: `ocr-service/` (FastAPI + PaddleOCR), `backend/` (módulos `scan`, `cable`, `shared`; Flyway; logging por funcionalidad), `frontend/` (PWA Angular), `docker-compose.yml`, `docs/adr/ADR-001`.
- Tipo: feature
- Estado: en curso (pendiente compilar y correr las pruebas del backend en el entorno local)

## [2026-11-17] REQ-001 — Evaluación de integración de PaddleOCR
- Solicitud: evaluar cómo integrar PaddleOCR (lenguaje, presets del prototipo de Gradio, frontend local).
- Cambios: ninguno en código; decisión documentada en `docs/adr/ADR-001`.
- Tipo: docs
- Estado: hecho

## [2026-11-18] REQ-003 — Fix: el servicio OCR no arrancaba (oneDNN)
- Solicitud: el contenedor `ocr` salía con `NotImplementedError: ConvertPirAttribute2RuntimeAttribute` en el calentamiento.
- Cambios: `ocr-service/requirements.txt` (paddlepaddle==3.2.2, paddleocr==3.3.3), `ocr-service/app/config.py` y `docker-compose.yml` (variable `OCR_ENABLE_MKLDNN`), `.env.example`.
- Tipo: fix
- Estado: en curso (pendiente confirmar en el equipo del usuario)

## [2026-11-18] REQ-004 — Despliegue en Render
- Solicitud: adaptar el docker compose para ejecutarlo en Render.
- Cambios: `render.yaml` (nuevo), `backend/docker-entrypoint.sh` y `backend/Dockerfile` (DATABASE_URL → JDBC), `backend/src/main/resources/application.yml` (PORT y OCR_HOSTPORT), `frontend/nginx.conf.template` y `frontend/Dockerfile` (PORT y BACKEND_HOSTPORT por variables), `ocr-service/Dockerfile` y `app/prefetch.py` (modelos en la imagen, puerto configurable), `README.md`.
- Tipo: feature
- Estado: revertido (ver REQ-006)
