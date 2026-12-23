# ColeccionaMe — Sistema de Gestión para Coleccionistas de Láminas con Spring Boot, JPA, MySQL y Auditoría
## EXAMEN TRANSVERSAL — DESARROLLO DE SOFTWARE WEB II (`IF205IINF`)

---

### DATOS DE IDENTIFICACIÓN
* **Institución:** Instituto Profesional San Sebastián (IPSS)
* **Asignatura:** Desarrollo de Software Web II (`IF205IINF`) — Sección `51` (`T3-26`)
* **Evaluación:** Examen Transversal
* **Docente:** Víctor Israel Cofré Farías
* **Integrantes (Grupo 06):** Ain Amarfi Cortés Catoni y Pía Constanza Alarcón Cabello
* **Año:** 2026
* **Repositorio:** [`github.com/aincatoni/coleccioname`](https://github.com/aincatoni/coleccioname) (rama `main`)
* **Stack Técnico:** **Java 21** (Temurin `21.0.13`) · **Spring Boot `3.5.7`** · **Spring Data JPA** · **MySQL 8** (`HikariCP`) · **OpenAPI 3 / Swagger UI** (`springdoc 2.8.9`) · **Thymeleaf** · **Docker + Railway**

---

**ColeccionaMe** es un sistema web y API REST desarrollado con **Spring Boot 3.5.7 (Java 21)** para administrar colecciones de láminas de álbumes de principio a fin: CRUD completo de álbumes y láminas, carga opcional de portadas y fotos locales (`/uploads/**`), carga masiva atómica de listados (`/lote`), ajuste rápido de cantidades (`+1` / `-1`), consulta de láminas faltantes y repetidas con totales acumulados, validaciones de integridad con mensajes claros en español y **auditoría transaccional en tiempo real** desacoplada mediante `AuditoriaEventoPort`.

> **Accesos rápidos para evaluación:**  
> - **Demo en línea Web MVC (Railway):** [`https://coleccioname-production.up.railway.app/albumes`](https://coleccioname-production.up.railway.app/albumes)  
> - **API REST en línea (Railway):** [`https://coleccioname-production.up.railway.app/api/albumes`](https://coleccioname-production.up.railway.app/api/albumes)  
> - **Swagger UI interactivo (Railway):** [`https://coleccioname-production.up.railway.app/swagger-ui.html`](https://coleccioname-production.up.railway.app/swagger-ui.html)  
> - **Catálogo completo de evidencias (84 capturas):** [`docs/capturas/README.md`](docs/capturas/README.md)  
> - **Checklist de pruebas verificadas:** [`docs/Checklist_Pruebas.md`](docs/Checklist_Pruebas.md)  
> - **Recursos de prueba API:** [`docs/ejemplos-api.json`](docs/ejemplos-api.json) · [`peticiones.http`](peticiones.http) · [`postman/Coleccioname.postman_collection.json`](postman/Coleccioname.postman_collection.json)

---

## Alcance y Trazabilidad a la Rúbrica (100 puntos)

- **Interfaz dual sobre la misma capa de negocio:** Los controladores REST (`/api/**`) y los controladores Web MVC Thymeleaf (`/**`) comparten exactamente los mismos `@Service`, validaciones y transacciones (arquitectura **CSR** estricta: `Controller → Service → Repository`).
- **Acceso abierto con seguridad defensiva:** Sin login ni roles (no requeridos por el enunciado), aplicando `@Valid`, `@InitBinder` con `setAllowedFields(...)` contra *mass assignment*, consultas JPA parametrizadas, escape XSS en Thymeleaf, prevención de *path traversal* en `LocalFileStorageService` y respuestas de error sin trazas internas.
- **Modelo mixto sin redundancia (`cantidad >= 0`):** El estado (`FALTANTE`, `TENIDA`, `REPETIDA`) y las repetidas (`cantidad - 1`) se calculan determinísticamente desde `cantidad`, evitando desincronizaciones.
- **Auditoría en tiempo real desacoplada (`AuditoriaEventoPort`):** Toda mutación se registra en `auditoria_eventos` dentro de la misma transacción (`@Transactional(rollbackFor = Exception.class)`), dejando preparado el perfil `application-nosql.properties` para MongoDB.

| # | Indicador de Rúbrica | Puntaje | Sección en este `README.md` | Evidencia principal en el repositorio |
|---|---|---|---|---|
| `IL1` | Configuración del Proyecto y Conexión con la Base de Datos | **20 pts** | [1. Configuración, Arquitectura y Conexión MySQL](#1-configuración-del-proyecto-arquitectura-y-conexión-mysql-il1--20-pts) | [`pom.xml`](pom.xml), [`application.properties`](src/main/resources/application.properties), [`sql/01_preparar_mysql.sql`](sql/01_preparar_mysql.sql), [`Dockerfile`](Dockerfile) |
| `IL3` | Modelo de Datos y API REST para la Gestión de Álbumes (Relacional y NoSQL) | **25 pts** | [2. Modelo de Datos, Patrones y API REST](#2-modelo-de-datos-patrones-de-diseño-y-api-rest-il3--25-pts) | `model/`, `repository/`, `controller/api/`, [`application-nosql.properties`](src/main/resources/application-nosql.properties) |
| `IL4` | Funcionalidades Especiales para el Manejo de Láminas | **25 pts** | [3. Funcionalidades Especiales e Interfaz Web MVC](#3-funcionalidades-especiales-para-láminas-e-interfaz-web-mvc-il4--25-pts) | `LaminaService.java`, `LocalFileStorageService.java`, `controller/web/`, `templates/` |
| `IL2` | Validaciones de Integridad y Auditoría en Tiempo Real | **20 pts** | [4. Validaciones, Seguridad Defensiva y Auditoría](#4-validaciones-de-integridad-seguridad-defensiva-y-auditoría-en-tiempo-real-il2--20-pts) | `validation/`, `exception/`, `audit/`, `TransaccionAuditoriaIntegrationTest.java` |
| `DOC` | Calidad del Informe y Documentación del Código | **10 pts** | [5. Plan de Pruebas](#5-plan-de-pruebas-ejecutado-y-resultados-verificados) y [6. Galería de Evidencias](#6-galería-de-evidencias-visuales-y-catálogo-completo) | Javadoc en español, Swagger UI, [`docs/ejemplos-api.json`](docs/ejemplos-api.json), [`docs/capturas/README.md`](docs/capturas/README.md) |
| | **TOTAL RÚBRICA** | **100 pts** | *Cobertura completa 100 % verificada* | **68/68 tests TDD (16 clases) · 42/42 verificación E2E MySQL · M-01..M-14 Web · TC-01..TC-19 MySQL · 84 capturas + demo en Railway** |

---

## 1. Configuración del Proyecto, Arquitectura y Conexión MySQL (`IL1` — 20 pts)

### Arquitectura por Capas (CSR + Puertos y Adaptadores)

```mermaid
flowchart TD
  CLI["Clientes: Navegador Web · Swagger UI · Postman · peticiones.http"] --> API["API REST (/api/**) + GlobalApiExceptionHandler"]
  CLI --> WEB["Web MVC Thymeleaf (/**) + GlobalWebExceptionHandler"]
  API --> SRV["Capa de Negocio: AlbumService · LaminaService · AuditoriaService (@Transactional)"]
  WEB --> SRV
  SRV --> REPO["Repositorios JPA: AlbumRepository · LaminaRepository"]
  SRV --> PORT_A["AuditoriaEventoPort (Puerto)"]
  SRV --> PORT_S["StorageService (Puerto)"]
  PORT_A --> ADP_JPA["JpaAuditoriaEventoAdapter (MySQL)"]
  PORT_A -.->|Perfil nosql| ADP_MONGO["Adaptador NoSQL de referencia (MongoDB)"]
  PORT_S --> ADP_FS["LocalFileStorageService (/uploads/**)"]
  REPO --> DB["MySQL 8 (ColeccionameHikariPool) · H2 MODE=MySQL en TDD"]
  ADP_JPA --> DB
```

### 1.1 Dependencias Maven (`pom.xml`)

| Dependencia | Categoría | Propósito en ColeccionaMe |
|---|---|---|
| `spring-boot-starter-web` | Base de clase | Controladores REST (`@RestController`), Jackson JSON, subida `multipart/form-data` y Tomcat embebido. |
| `spring-boot-starter-data-jpa` | Base de clase | ORM Hibernate, `JpaRepository`, `@EntityGraph`, `@Version` y Spring Data JPA Auditing. |
| `mysql-connector-j` | Base de clase | Driver JDBC oficial de MySQL 8 (`runtime`). |
| `spring-boot-starter-validation` | Base de clase | Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`, `@Size`, `@Min`) y anotaciones propias. |
| `lombok` | Base de clase | `@Getter`, `@Setter`, `@RequiredArgsConstructor` (procesado en `maven-compiler-plugin` para Java 21). |
| `spring-boot-starter-thymeleaf` | Complemento | Vistas HTML MVC renderizadas en servidor (`templates/`) sobre la misma capa `@Service`. |
| `springdoc-openapi-starter-webmvc-ui` (`2.8.9`) | Complemento | Especificación OpenAPI 3 (`/v3/api-docs`) y **Swagger UI** (`/swagger-ui.html`). |
| `spring-boot-starter-test` + `h2` | Pruebas TDD | JUnit 5, Mockito, AssertJ, `MockMvc`, `@DataJpaTest` y H2 en memoria `MODE=MySQL`. |

### 1.2 Perfiles de Configuración y Optimizaciones HikariCP / Hibernate

| Perfil | Archivo | Comportamiento principal |
|---|---|---|
| `default` | [`application.properties`](src/main/resources/application.properties) | Conecta a MySQL 8 (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), pool `ColeccionameHikariPool` (`maximum-pool-size=10`, `minimum-idle=2`), `open-in-view=false`, `batch_size=25`, `order_inserts=true`, `order_updates=true`, multipart `5MB/6MB`, `app.seed.enabled=true` y errores sin stacktrace. |
| `dev` | [`application-dev.properties`](src/main/resources/application-dev.properties) | Activa `spring.jpa.show-sql=true` y `format_sql=true` para inspección SQL local. |
| `test` | [`application-test.properties`](src/test/resources/application-test.properties) | Base H2 en memoria (`MODE=MySQL`), `ddl-auto=create-drop`, `app.seed.enabled=false` y uploads en `${java.io.tmpdir}`. |
| `prod` | [`application-prod.properties`](src/main/resources/application-prod.properties) | `spring.jpa.hibernate.ddl-auto=validate` y logs `INFO` sin exposición SQL. |
| `nosql` | [`application-nosql.properties`](src/main/resources/application-nosql.properties) | Configuración de referencia MongoDB (`spring.data.mongodb.uri`) para bitácora documental detrás de `AuditoriaEventoPort`. |

Además, [`DataInitializer`](src/main/java/cl/ipss/coleccioname/config/DataInitializer.java) carga de forma **idempotente** (verificando existencia previa por nombre/código) 2 álbumes semilla (*Mundial 2026 — Edicion Oficial* con 6 láminas y *Campeonato Nacional 2026* con 4 láminas) más sus eventos iniciales en `auditoria_eventos` (`origen = "SISTEMA"`).

---

## 2. Modelo de Datos, Patrones de Diseño y API REST (`IL3` — 25 pts)

### 2.1 Modelo Mixto por `cantidad >= 0` y Diagrama ER

Cada `Lamina` pertenece a un único `Album` (`N:1`, restricción única `uk_lamina_album_codigo (album_id, codigo)`) y almacena `cantidad >= 0`. El estado y las repetidas se derivan sin columnas redundantes:
- `cantidad == 0` → `FALTANTE` (`cantidadRepetidas = 0`)
- `cantidad == 1` → `TENIDA` (`cantidadRepetidas = 0`)
- `cantidad >= 2` → `REPETIDA` (`cantidadRepetidas = cantidad - 1`)

```mermaid
erDiagram
    albumes {
        BIGINT id PK
        VARCHAR nombre UK
        VARCHAR editorial
        VARCHAR descripcion
        VARCHAR imagen_url
        DATE fecha_lanzamiento
        VARCHAR tipo_laminas
        BIGINT version
        DATETIME creado_en
        DATETIME actualizado_en
        VARCHAR creado_por
        VARCHAR actualizado_por
    }

    laminas {
        BIGINT id PK
        BIGINT album_id FK
        VARCHAR codigo
        INT numero_orden
        VARCHAR nombre
        VARCHAR tipo_lamina
        VARCHAR seccion
        DATE fecha_lanzamiento
        VARCHAR imagen_url
        INT cantidad
        BIGINT version
        DATETIME creado_en
        DATETIME actualizado_en
        VARCHAR creado_por
        VARCHAR actualizado_por
    }

    auditoria_eventos {
        BIGINT id PK
        VARCHAR accion
        VARCHAR entidad
        BIGINT entidad_id
        BIGINT album_id
        VARCHAR usuario_responsable
        VARCHAR origen
        DATETIME fecha_hora
        TEXT detalle_anterior
        TEXT detalle_nuevo
    }

    albumes ||--o{ laminas : "contiene (uk_lamina_album_codigo)"
```

### 2.2 Patrones Implementados en el Código

1. **Estado derivado `@Transient` en [`Lamina.java`](src/main/java/cl/ipss/coleccioname/model/Lamina.java):**
```java
@Transient
public EstadoLamina getEstado() {
    int actual = cantidad != null ? cantidad : 0;
    if (actual <= 0) {
        return EstadoLamina.FALTANTE;
    }
    if (actual == 1) {
        return EstadoLamina.TENIDA;
    }
    return EstadoLamina.REPETIDA;
}

@Transient
public int getCantidadRepetidas() {
    int actual = cantidad != null ? cantidad : 0;
    return Math.max(0, actual - 1);
}
```

2. **Puerto de Auditoría (`AuditoriaEventoPort`) desacoplado de la persistencia ([`AuditoriaEventoPort.java`](src/main/java/cl/ipss/coleccioname/audit/AuditoriaEventoPort.java)):**
```java
public interface AuditoriaEventoPort {
    void registrar(AccionAuditoria accion,
                   String entidad,
                   Long entidadId,
                   Long albumId,
                   String origen,
                   String detalleAnterior,
                   String detalleNuevo);
}
```
La implementación activa [`JpaAuditoriaEventoAdapter`](src/main/java/cl/ipss/coleccioname/audit/JpaAuditoriaEventoAdapter.java) persiste en MySQL dentro de la transacción activa y puede sustituirse por un adaptador NoSQL activando el perfil `nosql`.

3. **Consultas derivadas Spring Data JPA y `@EntityGraph` anti-N+1 ([`LaminaRepository.java`](src/main/java/cl/ipss/coleccioname/repository/LaminaRepository.java)):**
```java
List<Lamina> findByAlbumIdAndCantidadOrderByIdAsc(Long albumId, Integer cantidad);
List<Lamina> findByAlbumIdAndCantidadGreaterThanOrderByIdAsc(Long albumId, Integer cantidad);
void deleteByAlbumId(Long albumId);

@EntityGraph(attributePaths = "album")
List<Lamina> findByCantidadOrderByAlbumIdAscIdAsc(Integer cantidad);

@EntityGraph(attributePaths = "album")
List<Lamina> findByCantidadGreaterThanOrderByAlbumIdAscIdAsc(Integer cantidad);
```

### 2.3 Catálogo Completo de Endpoints API REST (`20` endpoints)

> Los contratos completos de Request/Response están documentados en [`docs/ejemplos-api.json`](docs/ejemplos-api.json) y listos para ejecutar en [`peticiones.http`](peticiones.http) y [`postman/Coleccioname.postman_collection.json`](postman/Coleccioname.postman_collection.json).

#### Álbumes (`/api/albumes` — 6 endpoints)
| Método | Ruta | Descripción | Éxito | Errores |
|---|---|---|---|---|
| `GET` | `/api/albumes` | Lista álbumes con resumen estadístico (`AlbumResumenProjection`). Filtro opcional `?nombre=`. | `200` | — |
| `GET` | `/api/albumes/{albumId}` | Obtiene detalle completo de un álbum y su avance. | `200` | `400`, `404` |
| `POST` | `/api/albumes` | Crea un álbum nuevo validando unicidad de nombre. | `201` | `400`, `409` |
| `PUT` | `/api/albumes/{albumId}` | Actualiza los datos de un álbum existente. | `200` | `400`, `404`, `409` |
| `DELETE` | `/api/albumes/{albumId}` | Elimina un álbum vacío (`?forzar=true` borra en cascada sus láminas). | `204` | `404`, `409` |
| `POST` | `/api/albumes/{albumId}/imagen` | Sube o reemplaza portada del álbum (`multipart/form-data`, campo `archivo`). | `200` | `400`, `404`, `413`, `415` |

#### Láminas y Funcionalidades Especiales (`/api/albumes/{albumId}/laminas` y `/api/laminas` — 13 endpoints)
| Método | Ruta | Descripción | Éxito | Errores |
|---|---|---|---|---|
| `GET` | `/api/albumes/{albumId}/laminas` | Lista láminas del álbum con filtros combinados (`estado`, `tipo`, `seccion`, `q`). | `200` | `400`, `404` |
| `GET` | `/api/albumes/{albumId}/laminas/{laminaId}` | Obtiene el detalle de una lámina verificando pertenencia al álbum. | `200` | `404` |
| `POST` | `/api/albumes/{albumId}/laminas` | Crea una lámina normalizando código a mayúsculas. | `201` | `400`, `404`, `409` |
| `PUT` | `/api/albumes/{albumId}/laminas/{laminaId}` | Actualiza datos y/o cantidad de una lámina existente. | `200` | `400`, `404`, `409` |
| `DELETE` | `/api/albumes/{albumId}/laminas/{laminaId}` | Elimina la lámina y su foto local si existe. | `204` | `404` |
| `POST` | `/api/albumes/{albumId}/laminas/lote` | **Carga masiva atómica:** modos `CREAR_O_SUMAR`, `SOLO_CREAR`, `REEMPLAZAR_CANTIDAD`. | `200` | `400`, `404`, `409` |
| `PATCH` | `/api/albumes/{albumId}/laminas/{laminaId}/cantidad` | **Ajuste rápido:** modifica cantidad por `delta` (`+1`/`-1`) o `cantidad` absoluta. | `200` | `400`, `404` |
| `POST` | `/api/albumes/{albumId}/laminas/{laminaId}/foto` | Sube o reemplaza la foto opcional de la lámina (`multipart/form-data`, campo `archivo`). | `200` | `400`, `404`, `413`, `415` |
| `DELETE` | `/api/albumes/{albumId}/laminas/{laminaId}/foto` | Elimina la foto opcional sin borrar la lámina. | `200` | `404` |
| `GET` | `/api/albumes/{albumId}/laminas/faltantes` | Lista láminas con `cantidad == 0` del álbum y `totalFaltantes`. | `200` | `404` |
| `GET` | `/api/albumes/{albumId}/laminas/repetidas` | Lista láminas con `cantidad >= 2`, `cantidadRepetidas` y `totalEjemplaresRepetidos`. | `200` | `404` |
| `GET` | `/api/laminas/faltantes` | Lista global de láminas faltantes en todos los álbumes. | `200` | — |
| `GET` | `/api/laminas/repetidas` | Lista global de láminas repetidas y total de ejemplares repetidos. | `200` | — |

#### Auditoría (`/api/auditoria` — 1 endpoint)
| Método | Ruta | Descripción | Éxito | Errores |
|---|---|---|---|---|
| `GET` | `/api/auditoria` | Consulta la bitácora en tiempo real ordenada descendentemente (`entidad`, `accion`, `albumId`). | `200` | `400` |

---

## 3. Funcionalidades Especiales para Láminas e Interfaz Web MVC (`IL4` — 25 pts)

### 3.1 Funcionalidades Especiales en [`LaminaService`](src/main/java/cl/ipss/coleccioname/service/LaminaService.java)
- **Carga masiva atómica (`/lote`):** Acepta entre `1` y `500` láminas por lote, valida que no existan códigos repetidos dentro del mismo payload y aplica la estrategia indicada (`CREAR_O_SUMAR`, `SOLO_CREAR`, `REEMPLAZAR_CANTIDAD`). Al estar anotada con `@Transactional(rollbackFor = Exception.class)`, cualquier conflicto en el ítem *N* o fallo en la auditoría revierte toda la operación:
```java
@Transactional(rollbackFor = Exception.class)
public LoteResultadoResponse cargarLote(Long albumId, LaminaLoteRequest request, String origen) {
    Album album = buscarAlbumObligatorio(albumId);
    ModoCargaLote modo = request.getModo() != null ? request.getModo() : ModoCargaLote.CREAR_O_SUMAR;

    Set<String> codigosEnLote = new HashSet<>();
    for (LaminaLoteItemRequest item : request.getLaminas()) {
        String codigo = normalizarCodigo(item.getCodigo());
        if (!codigosEnLote.add(codigo)) {
            throw new ReglaNegocioException("laminas", "Codigo duplicado dentro del mismo lote: " + codigo);
        }
    }
    // Procesa cada item, actualiza o crea, y registra CARGA_MASIVA en auditoria_eventos
}
```
- **Ajuste rápido de cantidad (`PATCH .../cantidad`):** Exige exactamente `delta` o `cantidad` (no ambos) y rechaza cualquier resultado `< 0` con `400 Bad Request` sin alterar el registro.
- **Listados de faltantes y repetidas:** Consultas dedicadas por álbum y globales con totales calculados (`totalFaltantes`, `cantidadTotal`, `cantidadRepetidas = cantidad - 1`, `totalEjemplaresRepetidos`) y resumen porcentual por álbum (`AlbumResumenProjection`).
- **Almacenamiento seguro de fotos (`LocalFileStorageService`):** Valida archivo no vacío, tope `5 MB`, MIME permitido (`image/jpeg`, `image/png`, `image/webp`) y extensión coherente, asigna nombre `UUID`, verifica rutas normalizadas contra *path traversal* (`startsWith(directorioBase)`), elimina el archivo anterior al reemplazar/borrar y sirve estáticamente bajo `/uploads/**` vía [`WebMvcConfig`](src/main/java/cl/ipss/coleccioname/config/WebMvcConfig.java).

### 3.2 Interfaz Web MVC con Thymeleaf (`src/main/resources/templates/`)
- **Controladores:** `HomeWebController` (`/` → redirección a `/albumes`), `AlbumWebController` (`/albumes`, detalle con filtros por `estado`, `tipo`, `seccion` y `q`), `LaminaWebController` (CRUD, ajuste `+1`/`-1`, carga masiva `/lote`, `/faltantes`, `/repetidas`) y `AuditoriaWebController` (`/auditoria` con filtros).
- **Seguridad y UX MVC:** Patrón **PRG (Post/Redirect/Get)** con `RedirectAttributes` (evita reenvío de formularios al pulsar `F5`), `@InitBinder` con `setAllowedFields(...)` contra *mass assignment*, confirmación explícita en pantallas de eliminación, fuente local Poppins (`static/fonts/`) sin dependencias CDN externas y vistas de error amigables (`templates/error/400.html`, `404.html`, `409.html`, `500.html`).

---

## 4. Validaciones de Integridad, Seguridad Defensiva y Auditoría en Tiempo Real (`IL2` — 20 pts)

### 4.1 Reglas de Negocio y Validaciones (`RN-01` a `RN-14`)

| ID | Regla de Negocio / Validación | Capa | HTTP |
|---|---|---|---|
| `RN-01` | Validación estructural de DTOs y formularios (`@NotBlank`, `@NotNull`, `@Size`, `@Min(0)`). | DTO / `@Valid` | `400` |
| `RN-02` | `codigo` de lámina solo permite letras, números, `-` y `_` (1–30 caracteres), normalizado a mayúsculas (`@CodigoLaminaValido`). | Validador + `LaminaService` | `400` |
| `RN-03` | `imagenUrl` opcional debe ser `http(s)://...` o ruta interna `/uploads/...` (`@ImagenUrlValida`). | Validador DTO | `400` |
| `RN-04` | `fechaLanzamiento` del álbum entre `1900-01-01` y `hoy + 2 años` (`@FechaLanzamientoValida`). | Validador DTO | `400` |
| `RN-05` | `Lamina.fechaLanzamiento` (si se informa) no puede ser anterior a `album.fechaLanzamiento`. | `LaminaService` | `400` |
| `RN-06` | El `nombre` del `Album` debe ser único (insensible a mayúsculas/espacios). | `AlbumService` + `uk_album_nombre` | `409` |
| `RN-07` | El `codigo` de `Lamina` debe ser único dentro del mismo `Album` (`uk_lamina_album_codigo`). | `LaminaService` + UK BD | `409` |
| `RN-08` | Todo `albumId` / `laminaId` debe existir y la lámina debe pertenecer al álbum de la ruta. | `AlbumService` / `LaminaService` | `404` |
| `RN-09` | `cantidad` nunca puede ser negativa (`>= 0`); un ajuste resultante `< 0` es rechazado. | `LaminaService` | `400` |
| `RN-10` | Lote de 1–500 ítems sin códigos duplicados en el payload, ejecutado en transacción atómica. | `LaminaService` | `400` / `409` |
| `RN-11` | Eliminar un `Album` con láminas retorna `409 Conflict` por defecto; requiere `?forzar=true` para borrado en cascada. | `AlbumService` | `409` / `204` |
| `RN-12` | Subida `multipart/form-data` validada en MIME, extensión, tamaño `<= 5 MB` y ruta segura UUID. | `LocalFileStorageService` | `400` / `413` / `415` |
| `RN-13` | Control de concurrencia optimista mediante `@Version` (`ObjectOptimisticLockingFailureException`). | JPA + ExceptionHandler | `409` |
| `RN-14` | Toda mutación exitosa registra `AuditoriaEvento` en la misma transacción; si falla, hace rollback total. | `AuditoriaEventoPort` + Services | `500` (rollback) |

### 4.2 Manejo Uniforme de Errores y Tipos de Dato en Español
[`GlobalApiExceptionHandler`](src/main/java/cl/ipss/coleccioname/exception/GlobalApiExceptionHandler.java) devuelve siempre `ApiErrorResponse` sin stacktraces internos. Ante errores de tipo de dato (como enviar `"cantidad": "abc"` o `/api/albumes/abc`), intercepta `InvalidFormatException` y `MethodArgumentTypeMismatchException` devolviendo `400 Bad Request` con mensajes legibles en `erroresPorCampo`:
```json
{
  "timestamp": "2026-12-22T19:02:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Formato o tipo de dato invalido en la solicitud",
  "path": "/api/albumes/1/laminas",
  "erroresPorCampo": {
    "cantidad": "El campo 'cantidad' debe ser un número entero válido"
  }
}
```

### 4.3 Auditoría en Dos Niveles
1. **JPA Auditing (`@MappedSuperclass Auditable` + [`AuditorAwareImpl`](src/main/java/cl/ipss/coleccioname/audit/AuditorAwareImpl.java)):** Puebla automáticamente `creadoEn`, `actualizadoEn`, `creadoPor` y `actualizadoPor` leyendo el header opcional `X-Usuario` (o `"coleccionista"` por defecto).
2. **Bitácora Transaccional (`auditoria_eventos`):** Registra `CREAR`, `ACTUALIZAR`, `ELIMINAR`, `CARGA_MASIVA`, `ACTUALIZAR_CANTIDAD`, `SUBIR_FOTO` y `ELIMINAR_FOTO` con `origen` (`API`, `WEB`, `SISTEMA`), `detalleAnterior` y `detalleNuevo`, garantizando atomicidad ante fallos (`TransaccionAuditoriaIntegrationTest`).

---

## 5. Plan de Pruebas Ejecutado y Resultados Verificados

### 5.1 Resumen General de Verificación

| Suite / Verificación | Alcance | Resultado | Evidencia principal |
|---|---|---|---|
| **Suite TDD Automatizada (`./mvnw test`)** | **68 pruebas** en **16 clases** sobre H2 `MODE=MySQL` | **68 pass, 0 fail, 0 skipped** (~5,7 s) | [`test_automaticos_02.png`](docs/capturas/fase_4/test_automaticos_02.png) · [`F5-TC01_mvnw_test.png`](docs/capturas/fase_5/F5-TC01_mvnw_test.png) |
| **Verificación E2E contra MySQL 8 (`API-01`)** | Todos los endpoints REST (éxito + error) + rollback + tipo de dato | **42/42 PASS** | [`F5-API01_verificacion_endpoints_ok_error.png`](docs/capturas/fase_5/F5-API01_verificacion_endpoints_ok_error.png) |
| **Colección Postman (`Coleccioname.postman_collection.json`)** | 1 caso satisfactorio y 1 erróneo por endpoint | **36/36 capturas verificadas** | [`docs/capturas/fase_3/postman/`](docs/capturas/fase_3/postman/) |
| **Pruebas Manuales Web MVC (`M-01` a `M-14`)** | Navegación, responsive, validaciones, filtros, PRG, lote, auditoría | **14/14 OK** | [`docs/capturas/fase_4/`](docs/capturas/fase_4/) |
| **Pruebas Integrales MySQL Real (`TC-01` a `TC-19`, `UI-01`)** | Esquema, HikariCP, idempotencia de seed, Swagger, flujo web | **21/21 OK** | [`docs/capturas/fase_5/`](docs/capturas/fase_5/) |
| **Despliegue Producción (Railway + MySQL 8)** | Build Docker multi-stage + MySQL gestionado + volumen `/app/uploads` | **Operativo en línea** | [`proyecto_desplegado_en_railway.png`](docs/capturas/despliegue/proyecto_desplegado_en_railway.png) |

### 5.2 Listado Completo de la Suite Automatizada TDD (`68` pruebas en `16` clases)

| Capa | Clase de Prueba (`src/test/java/cl/ipss/coleccioname/...`) | Tests | Escenarios verificados |
|---|---|---:|---|
| **Contexto** | `ColeccionameApplicationTests` | 1 | Carga completa del contexto Spring Boot (`contextLoads`). |
| **Repositorios** | `repository/AlbumRepositoryTest` | 5 | Persistencia `Auditable` + `@Version`, restricción única `uk_album_nombre`, búsqueda insensible a mayúsculas, `@EntityGraph` tras limpiar contexto, proyección `AlbumResumenProjection` incluyendo álbum vacío. |
| **Repositorios** | `repository/LaminaRepositoryTest` | 5 | Estados derivados (`FALTANTE`/`TENIDA`/`REPETIDA`), unicidad compuesta `(album_id, codigo)`, consultas derivadas de faltantes/repetidas y `deleteByAlbumId`, listados globales con `@EntityGraph`, filtros combinados JPQL. |
| **Repositorios** | `repository/AuditoriaEventoRepositoryTest` | 1 | Persistencia y filtros ordenados descendentemente por `fechaHora`. |
| **Validación / Storage** | `validation/ValidacionDominioTest` | 3 | `@CodigoLaminaValido`, `@ImagenUrlValida` (`http(s)://` y `/uploads/...`) y `@FechaLanzamientoValida`. |
| **Validación / Storage** | `storage/LocalFileStorageServiceTest` | 4 | Guardado JPG/PNG/WEBP con UUID y borrado local, rechazo archivo vacío y `> 5 MB`, rechazo MIME/extensión incoherente, prevención de *path traversal*. |
| **Servicios** | `service/AlbumServiceTest` | 6 | Creación + auditoría, rechazo nombre duplicado, actualización + conflicto, cálculo porcentual y `404`, bloqueo `409` sin `forzar` y borrado en cascada con `forzar=true`, reemplazo de portada local. |
| **Servicios** | `service/LaminaServiceTest` | 5 | Normalización de código + fecha vs álbum, ajuste rápido con `delta`/valor absoluto y rechazo negativo, carga masiva en los 3 modos + duplicados en payload, listados faltantes/repetidas, subida/borrado de foto. |
| **Transacciones** | `service/TransaccionAuditoriaIntegrationTest` | 3 | Rollback completo al fallar auditoría al crear álbum, rollback total en carga masiva al fallar auditoría, rollback completo del lote al fallar el segundo ítem en modo `SOLO_CREAR`. |
| **API REST** | `controller/api/AlbumApiControllerTest` | 6 | CRUD completo, `404` inexistente, `409` duplicado case-insensitive, `400` en español por validación y path no numérico, subida y servido `/uploads/**`, borrado `409` y `204` forzado. |
| **API REST** | `controller/api/LaminaApiControllerTest` | 5 | CRUD + filtros combinados, `409` mismo álbum vs `201` distinto álbum, `404` lámina de otro álbum, `400` por fecha anterior y letras en campo numérico, subida/validación/borrado de foto. |
| **API REST** | `controller/api/LaminaEspecialesApiControllerTest` | 5 | Carga masiva (`CREAR_O_SUMAR` y `REEMPLAZAR_CANTIDAD`), rollback completo ante error en lote, `PATCH .../cantidad`, faltantes/repetidas por álbum y globales, contrato `/v3/api-docs`. |
| **API REST** | `controller/api/AuditoriaApiControllerTest` | 2 | Consulta tras mutaciones + filtros y `400` ante parámetros de filtro inválidos. |
| **Web MVC** | `controller/web/AlbumWebControllerTest` | 9 | Redirección `/`, listado con/sin filtro, creación PRG + auditoría `WEB`, subida multipart de portada, errores de validación/duplicado conservando campos, detalle con filtros y edición, borrado confirmado, vistas de error `404`/`400`. |
| **Web MVC** | `controller/web/LaminaWebControllerTest` | 7 | Creación con foto + auditoría `WEB`, errores conservando datos, edición y borrado de foto, ajuste `+1` y rechazo negativo, lote éxito y rollback, vistas `/faltantes` y `/repetidas`, eliminación confirmada. |
| **Web MVC** | `controller/web/AuditoriaWebControllerTest` | 1 | Listado y filtrado web de bitácora en `/auditoria`. |
| **TOTAL** | **16 clases de prueba** | **68** | **68 pass, 0 fail, 0 skipped** |

### 5.3 Pruebas Manuales de Interfaz Web MVC (`M-01` a `M-14`)

| ID | Flujo probado en navegador | Resultado | Evidencia |
|---|---|---|---|
| `M-01` | Abrir `/` y recorrer navegación (`Álbumes`, `Faltantes`, `Repetidas`, `Auditoría`, `Swagger UI`) | `OK` | [`F4-M01_home_menu.png`](docs/capturas/fase_4/F4-M01_home_menu.png) |
| `M-02` | Responsividad en ventana estrecha y navegación por teclado (`Tab`, `alt` en imágenes) | `OK` | [`F4-M02_responsive.png`](docs/capturas/fase_4/F4-M02_responsive.png) |
| `M-03` | Crear álbum con portada PNG/JPG y verificar PRG (sin reenvío con `F5`) | `OK` | [`F4-M03_album_creado_ok.png`](docs/capturas/fase_4/F4-M03_album_creado_ok.png) |
| `M-04` | Enviar formulario vacío y nombre duplicado (errores en español conservando datos) | `OK` | [`F4-M04_album_validacion_error.png`](docs/capturas/fase_4/F4-M04_album_validacion_error.png) · [`F4-M04b_album_duplicado_error.png`](docs/capturas/fase_4/F4-M04b_album_duplicado_error.png) |
| `M-05` | Subir archivo `.txt` como portada (mensaje amigable sin stacktrace) | `OK` | [`F4-M05_portada_invalida_error.png`](docs/capturas/fase_4/F4-M05_portada_invalida_error.png) |
| `M-06` | Filtrar grilla de láminas por sección y texto (`Messi`) y limpiar filtro | `OK` | [`F4-M06_grilla_filtros.png`](docs/capturas/fase_4/F4-M06_grilla_filtros.png) |
| `M-07` | Ajuste rápido `+1`/`-1` y rechazo amigable en cantidad `0` | `OK` | [`F4-M07_cantidad_ok.png`](docs/capturas/fase_4/F4-M07_cantidad_ok.png) · [`F4-M07b_cantidad_negativa_error.png`](docs/capturas/fase_4/F4-M07b_cantidad_negativa_error.png) |
| `M-08` | Crear lámina con foto y visualizarla en la grilla | `OK` | [`F4-M08_lamina_foto_ok.png`](docs/capturas/fase_4/F4-M08_lamina_foto_ok.png) |
| `M-09` | Carga masiva `/lote` válida y rechazo por código duplicado conservando textarea | `OK` | [`F4-M09_lote_ok.png`](docs/capturas/fase_4/F4-M09_lote_ok.png) · [`F4-M09b_lote_duplicado_error.png`](docs/capturas/fase_4/F4-M09b_lote_duplicado_error.png) |
| `M-10` | Vistas `/faltantes` (`cantidad == 0`) y `/repetidas` (`cantidad - 1` y total) | `OK` | [`F4-M10_faltantes.png`](docs/capturas/fase_4/F4-M10_faltantes.png) · [`F4-M10b_repetidas.png`](docs/capturas/fase_4/F4-M10b_repetidas.png) |
| `M-11` | Eliminar álbum con láminas: bloqueo `409` sin `forzar` y borrado con `forzar` | `OK` | [`F4-M11_borrar_sin_forzar_409.png`](docs/capturas/fase_4/F4-M11_borrar_sin_forzar_409.png) · [`F4-M11b_borrar_forzado_ok.png`](docs/capturas/fase_4/F4-M11b_borrar_forzado_ok.png) |
| `M-12` | Páginas de error amigables `404` (`/albumes/99999`) y `400` (`/albumes/abc`) | `OK` | [`F4-M12_error_404.png`](docs/capturas/fase_4/F4-M12_error_404.png) · [`F4-M12b_error_400.png`](docs/capturas/fase_4/F4-M12b_error_400.png) |
| `M-13` | Bitácora `/auditoria` y filtros por entidad/acción/álbum | `OK` | [`F4-M13_auditoria.png`](docs/capturas/fase_4/F4-M13_auditoria.png) |
| `M-14` | Flujo completo end-to-end (`TC-18`) con flash y auditoría en cada acción | `OK` | [`F4-M14_flujo_completo.png`](docs/capturas/fase_4/F4-M14_flujo_completo.png) |

### 5.4 Pruebas Integrales contra MySQL 8 Real (`TC-01` a `TC-19`, `API-01`, `UI-01`)

| ID | Escenario verificado | Herramienta | Resultado | Evidencia |
|---|---|---|---|---|
| `TC-01` | Ejecución completa `./mvnw test` (`68/68`) | Terminal | `OK` | [`F5-TC01_mvnw_test.png`](docs/capturas/fase_5/F5-TC01_mvnw_test.png) |
| `TC-02` | Tablas `albumes`, `laminas`, `auditoria_eventos`, log `ColeccionameHikariPool` e idempotencia al reiniciar | MySQL + Terminal | `OK` | [`F5-TC02_mysql_tablas.png`](docs/capturas/fase_5/F5-TC02_mysql_tablas.png) · [`F5-TC02b_hikari_log.png`](docs/capturas/fase_5/F5-TC02b_hikari_log.png) |
| `TC-03`–`TC-12` | CRUD álbumes (`201`/`200`/`409`), CRUD láminas (`201`/`409`/`400`), `/lote` atómico + rollback, `PATCH cantidad`, `/faltantes`, `/repetidas` | API / Postman / Script | `OK` | [`F5-API01_verificacion_endpoints_ok_error.png`](docs/capturas/fase_5/F5-API01_verificacion_endpoints_ok_error.png) · [`docs/capturas/fase_3/postman/`](docs/capturas/fase_3/postman/) |
| `TC-13`–`TC-14` | Subida de foto válida (`/uploads/...` accesible) y rechazo de `.txt`/archivo vacío (`415`/`400`) | API + Navegador | `OK` | [`F5-TC13_foto_ok.png`](docs/capturas/fase_5/F5-TC13_foto_ok.png) · [`10b_albumes_POST_415_portada_txt.png`](docs/capturas/fase_3/postman/10b_albumes_POST_415_portada_txt.png) |
| `TC-15`–`TC-17` | Borrado álbum `409` vs `204` (`?forzar=true`), `404` inexistente, `GET /api/auditoria` y `/auditoria` | API + Navegador | `OK` | [`F5-TC17b_auditoria_web.png`](docs/capturas/fase_5/F5-TC17b_auditoria_web.png) · [`34_auditoria_GET_200_consultar_bitacora.png`](docs/capturas/fase_3/postman/34_auditoria_GET_200_consultar_bitacora.png) |
| `TC-18` | Flujo web completo contra MySQL 8 real | Navegador | `OK` | [`F5-TC18_flujo_web.png`](docs/capturas/fase_5/F5-TC18_flujo_web.png) |
| `TC-19` | Letras en campo numérico (`"cantidad": "abc"`) y path `/api/albumes/abc` (`400` en español) | API / Postman | `OK` | [`04_albumes_GET_400_path_no_numerico.png`](docs/capturas/fase_3/postman/04_albumes_GET_400_path_no_numerico.png) · [`18_laminas_POST_400_letras_en_cantidad.png`](docs/capturas/fase_3/postman/18_laminas_POST_400_letras_en_cantidad.png) |
| `API-01` | Verificación E2E automatizada de todos los endpoints (caso satisfactorio + erróneo) | Script E2E MySQL | **`42/42 PASS`** | [`F5-API01_verificacion_endpoints_ok_error.png`](docs/capturas/fase_5/F5-API01_verificacion_endpoints_ok_error.png) |
| `UI-01` | Swagger UI (`/swagger-ui.html`) con todos los endpoints agrupados | Navegador | `OK` | [`F5-UI01_swagger_general.png`](docs/capturas/fase_5/F5-UI01_swagger_general.png) |

### 5.5 Cobertura de Endpoints REST en Postman (`36` capturas: 1 Éxito + 1 Error por Endpoint)

| Operación / Endpoint | Caso Satisfactorio (`2xx`) | Caso Erróneo (`4xx`) |
|---|---|---|
| `GET /api/albumes` y `GET /api/albumes/{id}` | [`01_albumes_GET_200_listar.png`](docs/capturas/fase_3/postman/01_albumes_GET_200_listar.png) · [`02_albumes_GET_200_obtener_por_id.png`](docs/capturas/fase_3/postman/02_albumes_GET_200_obtener_por_id.png) | [`03_albumes_GET_404_inexistente.png`](docs/capturas/fase_3/postman/03_albumes_GET_404_inexistente.png) · [`04_albumes_GET_400_path_no_numerico.png`](docs/capturas/fase_3/postman/04_albumes_GET_400_path_no_numerico.png) |
| `POST /api/albumes` | [`05_albumes_POST_201_crear.png`](docs/capturas/fase_3/postman/05_albumes_POST_201_crear.png) | [`06_albumes_POST_409_nombre_duplicado.png`](docs/capturas/fase_3/postman/06_albumes_POST_409_nombre_duplicado.png) |
| `PUT /api/albumes/{id}` | [`07_albumes_PUT_200_actualizar.png`](docs/capturas/fase_3/postman/07_albumes_PUT_200_actualizar.png) | [`08_albumes_PUT_400_nombre_vacio.png`](docs/capturas/fase_3/postman/08_albumes_PUT_400_nombre_vacio.png) |
| `POST /api/albumes/{id}/imagen` | [`09_albumes_POST_200_subir_portada.png`](docs/capturas/fase_3/postman/09_albumes_POST_200_subir_portada.png) | [`10_albumes_POST_400_subir_portada_sin_archivo.png`](docs/capturas/fase_3/postman/10_albumes_POST_400_subir_portada_sin_archivo.png) · [`10b_albumes_POST_415_portada_txt.png`](docs/capturas/fase_3/postman/10b_albumes_POST_415_portada_txt.png) |
| `DELETE /api/albumes/{id}` | [`12_albumes_DELETE_204_eliminar_forzado.png`](docs/capturas/fase_3/postman/12_albumes_DELETE_204_eliminar_forzado.png) | [`11_albumes_DELETE_409_con_laminas_sin_forzar.png`](docs/capturas/fase_3/postman/11_albumes_DELETE_409_con_laminas_sin_forzar.png) |
| `GET .../laminas` y `GET .../laminas/{id}` | [`13_laminas_GET_200_listar_por_album.png`](docs/capturas/fase_3/postman/13_laminas_GET_200_listar_por_album.png) · [`14_laminas_GET_200_obtener_por_id.png`](docs/capturas/fase_3/postman/14_laminas_GET_200_obtener_por_id.png) | [`15_laminas_GET_404_inexistente_en_album.png`](docs/capturas/fase_3/postman/15_laminas_GET_404_inexistente_en_album.png) |
| `POST .../laminas` | [`16_laminas_POST_201_crear_vinicius.png`](docs/capturas/fase_3/postman/16_laminas_POST_201_crear_vinicius.png) | [`17_laminas_POST_409_codigo_duplicado.png`](docs/capturas/fase_3/postman/17_laminas_POST_409_codigo_duplicado.png) · [`18_laminas_POST_400_letras_en_cantidad.png`](docs/capturas/fase_3/postman/18_laminas_POST_400_letras_en_cantidad.png) |
| `PUT .../laminas/{id}` | [`19_laminas_PUT_200_actualizar_messi.png`](docs/capturas/fase_3/postman/19_laminas_PUT_200_actualizar_messi.png) | [`20_laminas_PUT_400_fecha_anterior_al_album.png`](docs/capturas/fase_3/postman/20_laminas_PUT_400_fecha_anterior_al_album.png) |
| `DELETE .../laminas/{id}` | [`21_laminas_DELETE_204_eliminar.png`](docs/capturas/fase_3/postman/21_laminas_DELETE_204_eliminar.png) | [`22_laminas_DELETE_404_eliminar_inexistente.png`](docs/capturas/fase_3/postman/22_laminas_DELETE_404_eliminar_inexistente.png) |
| `POST` y `DELETE .../laminas/{id}/foto` | [`23_laminas_POST_200_subir_foto_messi.png`](docs/capturas/fase_3/postman/23_laminas_POST_200_subir_foto_messi.png) · [`25_laminas_DELETE_200_eliminar_foto.png`](docs/capturas/fase_3/postman/25_laminas_DELETE_200_eliminar_foto.png) | [`24_laminas_POST_400_subir_foto_sin_archivo.png`](docs/capturas/fase_3/postman/24_laminas_POST_400_subir_foto_sin_archivo.png) |
| `POST .../laminas/lote` (Carga masiva) | [`26_especiales_POST_200_carga_masiva_lote.png`](docs/capturas/fase_3/postman/26_especiales_POST_200_carga_masiva_lote.png) | [`27_especiales_POST_400_lote_duplicados_rollback.png`](docs/capturas/fase_3/postman/27_especiales_POST_400_lote_duplicados_rollback.png) |
| `PATCH .../laminas/{id}/cantidad` | [`28_especiales_PATCH_200_ajustar_cantidad_mas1.png`](docs/capturas/fase_3/postman/28_especiales_PATCH_200_ajustar_cantidad_mas1.png) | [`29_especiales_PATCH_400_ajustar_cantidad_negativa.png`](docs/capturas/fase_3/postman/29_especiales_PATCH_400_ajustar_cantidad_negativa.png) |
| `GET .../faltantes` y `.../repetidas` (álbum y global) | [`30_especiales_GET_200_faltantes_album.png`](docs/capturas/fase_3/postman/30_especiales_GET_200_faltantes_album.png) · [`31_especiales_GET_200_repetidas_album.png`](docs/capturas/fase_3/postman/31_especiales_GET_200_repetidas_album.png) · [`32_especiales_GET_200_faltantes_globales.png`](docs/capturas/fase_3/postman/32_especiales_GET_200_faltantes_globales.png) · [`33_especiales_GET_200_repetidas_globales.png`](docs/capturas/fase_3/postman/33_especiales_GET_200_repetidas_globales.png) | Cubiertos en `TC-11b`/`TC-12b` (`404` álbum inexistente) en [`F5-API01`](docs/capturas/fase_5/F5-API01_verificacion_endpoints_ok_error.png) |
| `GET /api/auditoria` | [`34_auditoria_GET_200_consultar_bitacora.png`](docs/capturas/fase_3/postman/34_auditoria_GET_200_consultar_bitacora.png) | [`35_auditoria_GET_400_accion_invalida.png`](docs/capturas/fase_3/postman/35_auditoria_GET_400_accion_invalida.png) |

---

## 6. Galería de Evidencias Visuales y Catálogo Completo

### Muestra Visual Representativa

| Web MVC (`Álbumes`) | Grilla de Láminas y Filtros | Bitácora de Auditoría | Producción en Railway |
|---|---|---|---|
| ![Home Web](docs/capturas/fase_4/F4-M01_home_menu.png) | ![Grilla Filtros](docs/capturas/fase_4/F4-M06_grilla_filtros.png) | ![Auditoría Web](docs/capturas/fase_4/F4-M13_auditoria.png) | ![Railway Prod](docs/capturas/despliegue/proyecto_desplegado_en_railway.png) |

| Swagger UI (`/swagger-ui.html`) | Carga Masiva Lote (`200 OK`) | Lote Duplicado / Rollback (`400`) | Repetidas por Álbum (`200 OK`) |
|---|---|---|---|
| ![Swagger UI](docs/capturas/fase_5/F5-UI01_swagger_general.png) | ![Lote OK](docs/capturas/fase_3/postman/26_especiales_POST_200_carga_masiva_lote.png) | ![Lote Rollback](docs/capturas/fase_3/postman/27_especiales_POST_400_lote_duplicados_rollback.png) | ![Repetidas Álbum](docs/capturas/fase_3/postman/31_especiales_GET_200_repetidas_album.png) |

| Suite TDD (`68/68` OK) | MySQL Real (`TC-02` Idempotente) | Verificación E2E (`42/42 PASS`) | Topología y Logs Railway |
|---|---|---|---|
| ![Tests 68/68](docs/capturas/fase_4/test_automaticos_02.png) | ![MySQL Tablas](docs/capturas/fase_5/F5-TC02_mysql_tablas.png) | ![API-01 42/42](docs/capturas/fase_5/F5-API01_verificacion_endpoints_ok_error.png) | ![Railway Config](docs/capturas/despliegue/configurando_proyecto_en_railway.png) |

### Catálogo Completo por Carpeta (`84` capturas)

| Carpeta | Capturas | Enlace directo |
|---|---:|---|
| Fases 0–2 (Bootstrap, Repositorios, Servicios) | 4 | [`docs/capturas/`](docs/capturas/) |
| Fase 3 — Base (TDD API, MySQL, HikariCP, cURL, Swagger) | 8 | [`docs/capturas/fase_3/`](docs/capturas/fase_3/) |
| Fase 3 — Postman (1 éxito + 1 error por endpoint) | 36 | [`docs/capturas/fase_3/postman/`](docs/capturas/fase_3/postman/) |
| Fase 4 — Web MVC Thymeleaf (`M-01`..`M-14` + TDD `68/68`) | 26 | [`docs/capturas/fase_4/`](docs/capturas/fase_4/) |
| Fase 5 — Verificación Integral MySQL 8 Real | 8 | [`docs/capturas/fase_5/`](docs/capturas/fase_5/) |
| Despliegue en Producción (Railway + MySQL 8) | 2 | [`docs/capturas/despliegue/`](docs/capturas/despliegue/) |
| **Índice navegable completo** | **84** | [`docs/capturas/README.md`](docs/capturas/README.md) |

---

## 7. Ejecución Local, Despliegue en Producción y Estructura del Repositorio

### 7.1 Requisitos
- **Java 21** (Temurin OpenJDK `21.0.13`)
- **MySQL 8+**
- **Maven Wrapper** incluido (`./mvnw`)

### 7.2 Ejecución Local

1. **Preparar la base de datos MySQL:**
   ```bash
   mysql -u root < sql/01_preparar_mysql.sql
   ```
   *(Opcional)* Si tu instancia MySQL usa credenciales o URL distintas a `root` sin clave en `localhost:3306`:
   ```bash
   export DB_URL="jdbc:mysql://localhost:3306/coleccioname_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8"
   export DB_USERNAME="root"
   export DB_PASSWORD="tu_password"
   ```
2. **Levantar la aplicación:**
   ```bash
   ./mvnw spring-boot:run
   ```
3. **Ejecutar suite de pruebas automatizadas (TDD):**
   ```bash
   ./mvnw test
   ```
   Las pruebas utilizan **H2 en memoria en modo MySQL** (`application-test.properties`), por lo que no modifican los datos locales de MySQL.

### 7.3 Rutas Principales (Local y Producción Railway)

| Recurso | Local | Producción (Railway) |
|---|---|---|
| **Interfaz Web MVC (Thymeleaf)** | `http://localhost:8080/albumes` | https://coleccioname-production.up.railway.app/albumes |
| **API REST (Álbumes y Láminas)** | `http://localhost:8080/api/albumes` | https://coleccioname-production.up.railway.app/api/albumes |
| **Swagger UI (OpenAPI 3)** | `http://localhost:8080/swagger-ui.html` | https://coleccioname-production.up.railway.app/swagger-ui.html |

### 7.4 Despliegue en Producción (Docker y Railway)

El proyecto incluye un [`Dockerfile`](Dockerfile) multi-stage (`eclipse-temurin:21-jdk-alpine` para compilar con `./mvnw` y `eclipse-temurin:21-jre-alpine` para ejecución liviana), puerto dinámico (`server.port=${PORT:8080}`) y ajuste de memoria JVM (`JAVA_TOOL_OPTIONS="-Xms128m -Xmx300m"`).

1. **Arquitectura en Railway:**
   - **Servicio de aplicación (`coleccioname`):** construido automáticamente desde `Dockerfile` en cada push a `main`.
   - **Servicio de base de datos (`MySQL`):** instancia MySQL 8 con volumen propio (`mysql-volume`).
   - **Volumen persistente (`coleccioname-volume`):** montado en `/app/uploads` para conservar portadas y fotos de láminas entre reinicios y redespliegues.
2. **Variables de Entorno (sin exponer credenciales reales en el repositorio):**

| Variable | Valor de referencia en Railway | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8` | Cadena JDBC hacia MySQL |
| `DB_USERNAME` | `${{MySQL.MYSQLUSER}}` | Usuario de base de datos |
| `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | Contraseña de base de datos |
| `UPLOADS_DIR` | `/app/uploads` | Directorio del volumen persistente (definido por defecto en `Dockerfile`) |
| `PORT` | Inyectado automáticamente por Railway | Puerto HTTP de escucha (`server.port=${PORT:8080}`) |

3. **Notas de Arranque y Perfiles:**
   - Al iniciar por primera vez, `DataInitializer` carga de forma idempotente los álbumes y láminas semilla cuando `app.seed.enabled=true`.
   - El perfil `prod` (`--spring.profiles.active=prod`) configura `spring.jpa.hibernate.ddl-auto=validate` para validar el esquema existente sin alterarlo.

### 7.5 Estructura del Repositorio

```text
coleccioname/
├─ README.md                                 # Documentación maestra (100 pts de rúbrica)
├─ Dockerfile                                # Build multi-stage Java 21 + volumen /app/uploads
├─ pom.xml                                   # Maven Spring Boot 3.5.7 + JPA + MySQL + Springdoc + H2
├─ mvnw / mvnw.cmd                           # Maven Wrapper
├─ peticiones.http                           # Colección reproducible de requests HTTP
├─ postman/Coleccioname.postman_collection.json
├─ sql/01_preparar_mysql.sql                 # Creación de esquema coleccioname_db utf8mb4
├─ docs/
│  ├─ Checklist_Pruebas.md                   # Checklist de verificación Fases 4 y 5
│  ├─ ejemplos-api.json                      # Contratos JSON Request/Response de referencia
│  └─ capturas/                              # Catálogo de 84 capturas + docs/capturas/README.md
└─ src/
   ├─ main/
   │  ├─ java/cl/ipss/coleccioname/
   │  │  ├─ audit/                           # AuditorAwareImpl, AuditoriaEventoPort, JpaAuditoriaEventoAdapter
   │  │  ├─ config/                          # DataInitializer, JpaAuditingConfig, OpenApiConfig, WebMvcConfig
   │  │  ├─ controller/{api,web}/            # Controladores REST (/api/**) y Web MVC (/**)
   │  │  ├─ dto/{request,response}/          # DTOs validados y proyecciones/respuestas uniformes
   │  │  ├─ exception/                       # Excepciones de negocio + GlobalApi/WebExceptionHandler
   │  │  ├─ model/                           # Auditable, Album, Lamina, AuditoriaEvento y enums
   │  │  ├─ repository/                      # AlbumRepository, LaminaRepository, AuditoriaEventoRepository
   │  │  ├─ service/                         # AlbumService, LaminaService, AuditoriaService
   │  │  ├─ storage/                         # StorageService, LocalFileStorageService
   │  │  └─ validation/                      # @CodigoLaminaValido, @ImagenUrlValida, @FechaLanzamientoValida
   │  └─ resources/
   │     ├─ application*.properties          # Perfiles default, dev, prod y nosql
   │     ├─ static/{css,fonts,js}/           # Estilos locales, Poppins WOFF2 y fallback de imágenes
   │     └─ templates/{albumes,laminas,auditoria,error,fragments}/
   └─ test/
      ├─ java/cl/ipss/coleccioname/          # 16 clases TDD (68 pruebas)
      └─ resources/application-test.properties
```
