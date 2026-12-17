<div align="center">

# 🔌 Cable Trace · Etiquetas

**Escanea la marquilla de un cable con el celular y encuentra la otra punta.**
Pensado para estudios de grabación: racks, patch panels, mesas, wallboxes y equipos.

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F) ![Angular](https://img.shields.io/badge/Angular-PWA-DD0031) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1) ![PaddleOCR](https://img.shields.io/badge/OCR-PaddleOCR-0062B1) ![Estado](https://img.shields.io/badge/estado-prototipo%20v0.2-yellow)

</div>

> [!WARNING]
> **La rama `develop` necesita una limpieza antes de ejecutarse.** Ver [Paso 0](#paso-0--limpiar-develop-obligatorio).

## 📱 Así se ve

| Escanear | Resultado | No registrada |
|:---:|:---:|:---:|
| <img src="docs/images/p01-escaneo.png" width="240" alt="Pantalla de escaneo"> | <img src="docs/images/p02-resultado.png" width="240" alt="Resultado de consulta"> | <img src="docs/images/p03-consulta.png" width="240" alt="Marquilla no registrada con sugerencia"> |

| Inventario | Nueva marquilla |
|:---:|:---:|
| <img src="docs/images/p06-marquillas.png" width="240" alt="Listado de marquillas"> | <img src="docs/images/p07-formulario.png" width="240" alt="Formulario de marquilla"> |

<sub>Capturas del frontend con datos ficticios y un backend simulado. La de escaneo muestra el aviso que sale cuando no se puede abrir la cámara trasera.</sub>

## 🎯 Qué hace

```mermaid
flowchart LR
    A[📷 Capturar marquilla] --> B[🔎 OCR con PaddleOCR]
    B --> C[✏️ Revisar el texto]
    C --> D{¿Está en el inventario?}
    D -- Sí --> E[📍 Origen y destino]
    D -- No --> F[💡 Sugerir la más parecida]
    F --> C
    D -- No --> G[➕ Registrar marquilla]
```

| Funcionalidad | Detalle |
|---|---|
| Escaneo | Cámara trasera en vivo y captura recortada; texto editable antes de consultar |
| Consulta | Coincidencia exacta o candidatos por similitud (Levenshtein) |
| Inventario | Alta y edición de marquillas con sus extremos, equipos y puertos |
| Importación | Excel `.xlsx` con reporte de filas rechazadas ([manual](docs/manuals/IMPORTACION_EXCEL.md)) |
| Trazabilidad | Log por funcionalidad en consola y en archivo |

## 🏗️ Arquitectura

```mermaid
flowchart LR
    U((Técnico)) --> F["Angular PWA<br/>(nginx)"]
    F -- "/api" --> B["Spring Boot<br/>Java 21"]
    B -- HTTP --> O["Servicio OCR<br/>FastAPI + PaddleOCR"]
    B -- JDBC --> P[("PostgreSQL 16<br/>Flyway")]
    B --> L[/"logs/"/]
```

El backend es **hexagonal y organizado por módulo**: `api → application → domain ← infrastructure`.

| Módulo | Responsabilidad |
|---|---|
| `scan` | Recibe la imagen y habla con el motor OCR |
| `cable` | Consulta por código y sugerencias |
| `label` | Interpreta los formatos de marquilla guardados en la base |
| `inventory` | Marquillas e importación de Excel |
| `location` | Catálogos, ubicaciones, equipos y puertos |
| `project` | Proyecto activo |
| `shared` | Logging, excepciones y base común |

### Recorrido de un escaneo

```mermaid
sequenceDiagram
    actor T as Técnico
    participant A as Angular
    participant S as Spring Boot
    participant O as OCR
    participant D as PostgreSQL
    T->>A: Captura la marquilla
    A->>S: POST /api/scan
    S->>O: POST /ocr
    O-->>S: líneas y confianza
    S-->>A: texto leído
    T->>A: Corrige y consulta
    A->>S: GET /api/cables/search?code=
    S->>D: Busca en el proyecto activo
    D-->>S: coincidencia o candidatos
    S-->>A: resultado
```

### Patrones de diseño

| Patrón | Dónde |
|---|---|
| Adapter | `OcrEngine` → `PaddleOcrHttpAdapter`; `LabelReader` en Angular |
| Strategy | `SimilarityStrategy`, `LabelParser`, `EquipmentIconStrategy` |
| Factory | `LabelParserFactory`, `CableViewFactory` |
| Chain of Responsibility | `TextNormalizationChain` |
| Template Method | `AbstractImportUseCase` |
| Repository | Puertos de dominio implementados con JDBC |
| Facade | `CableLookupFacade` |
| Decorator / AOP | `@LogFeature` en backend y frontend |

### Modelo de datos (tablas principales)

```mermaid
erDiagram
    proyecto ||--o{ ubicacion : tiene
    ubicacion ||--o{ equipo : aloja
    equipo ||--o{ puerto : expone
    proyecto ||--o{ formato_marquilla : define
    formato_marquilla ||--o{ formato_segmento : compone
    proyecto ||--o{ marquilla : registra
    marquilla ||--o{ extremo : une
    puerto |o--o{ extremo : resuelve
    proyecto ||--o{ importacion : carga
    importacion ||--o{ importacion_error : reporta
```

## 🚀 Ejecutarlo

**Necesitas:** Git y Docker con Docker Compose.

### Paso 0 · Limpiar `develop` (obligatorio)

Quedaron archivos del prototipo que REQ-010 ya había reemplazado. Hay migraciones Flyway con versión repetida (`V1` y `V2`) y clases JPA sin su dependencia en `pom.xml`.

```bash
git checkout develop
M=backend/src/main/resources/db/migration
J=backend/src/main/java/com/etiquetas/cables
git rm $M/V1__create_schema.sql $M/V2__seed_sample_data.sql $M/V3__seed_equipment_icons.sql
git rm $J/cable/infrastructure/persistence/{CableEntity,JpaCableRepository,SpringDataCableRepository}.java
git rm $J/shared/constants/ProjectConstants.java
git commit -m "fix: eliminar restos del prototipo reemplazados en REQ-010"
```

### Paso 1 · Levantar

```bash
git clone https://github.com/ferparra99/Etiquetas.git
cd Etiquetas
git checkout develop
cp .env.example .env        # cambia la contraseña
docker compose up --build
```

La primera vez, el servicio OCR descarga los modelos y tarda en quedar listo.

| Servicio | Dirección |
|---|---|
| Aplicación | http://localhost:8080 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OCR (documentación) | http://localhost:8000/docs |
| PostgreSQL | `127.0.0.1:5432` |

### Paso 2 · Cargar datos de demostración

```bash
docker compose exec -T postgres psql -U etiquetas -d etiquetas < database/sample-data/demo_marquillas.sql
```

Consulta `DEMO SWITCH` en la app. Si cambiaste usuario o base en `.env`, ajusta el comando.

### Alternativa para equipos modestos

`compose.local.yml` limita memoria y usa un OCR más liviano (PP-OCRv4).

```bash
docker compose -f compose.local.yml up -d --build    # app en http://127.0.0.1:8081
```

### Probar desde el celular

El navegador solo abre la cámara con **HTTPS** o en `localhost`. Un túnel sirve para pruebas:

```bash
cloudflared tunnel --url http://localhost:8080
```

> [!CAUTION]
> La aplicación no tiene inicio de sesión: quien tenga la dirección del túnel puede ver y editar el inventario. Úsalo solo con datos de demostración y ciérralo al terminar.

Sin HTTPS, por `http://IP_DEL_PC:8080`, puedes escribir el código a mano.

### Desarrollo del frontend

Con el backend de Docker corriendo (puerto 8081):

```bash
cd frontend
npm ci
npm start      # http://localhost:4200
npm test       # requiere Chrome
```

Pruebas del backend (JDK 21 y Maven): `cd backend && mvn test`.

## 🔗 API

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/scan` | Leer una imagen (`file`) |
| GET | `/api/cables/search?code=` | Consultar una marquilla |
| GET, POST | `/api/marquillas` | Listar y crear |
| GET, PUT | `/api/marquillas/{id}` | Ver y editar |
| GET, POST | `/api/importaciones` | Historial y carga de Excel (`archivo`) |
| GET | `/api/importaciones/{id}` | Detalle de una carga |
| GET, POST | `/api/ubicaciones`, `/api/equipos` | Ubicaciones y equipos |
| GET | `/api/equipos/{id}/puertos` | Puertos de un equipo |
| GET | `/api/catalogos/{clave}` | Catálogos |
| POST | `/api/client-logs` | Logs del frontend |

## 🧯 Si algo falla

| Síntoma | Qué hacer |
|---|---|
| `Found more than one migration with version 1` | Aplica el Paso 0 |
| `package jakarta.persistence does not exist` | Aplica el Paso 0 |
| Flyway reporta *checksum mismatch* o vienes del prototipo | `docker compose down -v` (**borra la base**) y vuelve a levantar |
| El OCR falla con un error de oneDNN | `OCR_ENABLE_MKLDNN=false` en `.env` |
| La cámara no abre | Usa HTTPS o `localhost` y revisa el permiso del navegador |

Ver registros: `docker compose logs -f backend ocr`

## 📝 Logs y reglas de trabajo

- Cada funcionalidad marcada con `@LogFeature("nombre")` registra inicio, fin, duración y errores.
- Salida en consola y en `backend/logs/etiquetas-AAAA-MM-DD.log`.
- Todo cambio se anota en [`REQUESTS_LOG.md`](docs/changelog/REQUESTS_LOG.md).
- Los datos reales de marquillas **no se versionan** ([ADR-003](docs/adr/ADR-003-datos-confidenciales-fuera-del-repo.md)).

## 🗺️ Hoja de ruta

```mermaid
flowchart LR
    R0[R0 Estabilizar] --> R1[R1 Datos] --> R2[R2 Formatos] --> R3[R3 Importación] --> R4[R4 Búsqueda] --> R5[R5 Edición e historial] --> R6[R6 Campo] --> R7[R7 Cierre v1]
```

El detalle de cada fase está en el [roadmap](docs/ROADMAP_ALINEACION_Etiquetas.md).

## 📚 Documentación

[Índice](docs/README.md) · [Estado y pendientes](docs/COMPACT_Etiquetas.md) · [Roadmap](docs/ROADMAP_ALINEACION_Etiquetas.md) · [Frontend](frontend/README.md) · [Decisiones (ADR)](docs/adr)
