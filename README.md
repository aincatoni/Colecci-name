# ColeccionaMe

Sistema de gestión para coleccionistas de láminas de álbumes desarrollado con **Spring Boot 3.5.7 (Java 21)**, **Spring Data JPA**, **MySQL 8**, **OpenAPI / Swagger UI** y **Thymeleaf**.

---

## Datos Académicos
- **Institución:** Instituto Profesional San Sebastián (IPSS)
- **Asignatura:** Desarrollo de Software Web II (`IF205IINF`) — Sección `51` (`T3-26`)
- **Evaluación:** Examen Transversal
- **Docente:** Víctor Israel Cofré Farías
- **Integrantes (Grupo 06):** Ain Amarfi Cortés Catoni y Pía Constanza Alarcón Cabello

---

## Requisitos
- **Java 21** (Temurin OpenJDK `21.0.13`)
- **MySQL 8+**
- **Maven Wrapper** incluido (`./mvnw`)

---

## Ejecución

### 1. Preparar la base de datos MySQL
```bash
mysql -u root < sql/01_preparar_mysql.sql
```

*(Opcional)* Si tu instancia MySQL usa credenciales o URL distintas a `root` sin clave en `localhost:3306`:
```bash
export DB_URL="jdbc:mysql://localhost:3306/coleccioname_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8"
export DB_USERNAME="root"
export DB_PASSWORD="tu_password"
```

### 2. Levantar la aplicación
```bash
./mvnw spring-boot:run
```

### 3. Ejecutar suite de pruebas automatizadas (TDD)
```bash
./mvnw test
```
Las pruebas utilizan **H2 en memoria en modo MySQL** (`application-test.properties`), por lo que no modifican los datos locales de MySQL.

---

## Rutas Principales (Local)
- **Interfaz Web MVC (Thymeleaf):** `http://localhost:8080/albumes`
- **API REST (Álbumes y Láminas):** `http://localhost:8080/api/albumes`
- **Documentación Interactiva Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Repositorio GitHub:** https://github.com/aincatoni/coleccioname

---

## Demo en Línea (Railway)
La aplicación se encuentra desplegada y operativa en **Railway** conectada a una instancia gestionada de **MySQL 8** y un volumen persistente para imágenes subidas:

- **Interfaz Web MVC (Thymeleaf):** https://coleccioname-production.up.railway.app/albumes
- **API REST (Álbumes y Láminas):** https://coleccioname-production.up.railway.app/api/albumes
- **Documentación Interactiva Swagger UI:** https://coleccioname-production.up.railway.app/swagger-ui.html

---

## Despliegue en Producción (Docker y Railway)

El proyecto incluye un `Dockerfile` multi-stage (`eclipse-temurin:21-jdk-alpine` para compilar con `./mvnw` y `eclipse-temurin:21-jre-alpine` para ejecución liviana), puerto dinámico (`server.port=${PORT:8080}`) y ajuste de memoria JVM (`JAVA_TOOL_OPTIONS="-Xms128m -Xmx300m"`).

### 1. Arquitectura en Railway
1. **Servicio de aplicación (`coleccioname`):** construido automáticamente desde `Dockerfile` en cada push a `main`.
2. **Servicio de base de datos (`MySQL`):** instancia MySQL 8 con volumen propio (`mysql-volume`).
3. **Volumen persistente (`coleccioname-volume`):** montado en `/app/uploads` para conservar portadas y fotos de láminas entre reinicios y redespliegues.

### 2. Variables de Entorno
Configurar en el servicio de la aplicación (sin exponer credenciales reales en el repositorio):

| Variable | Valor de referencia en Railway | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8` | Cadena JDBC hacia MySQL |
| `DB_USERNAME` | `${{MySQL.MYSQLUSER}}` | Usuario de base de datos |
| `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | Contraseña de base de datos |
| `UPLOADS_DIR` | `/app/uploads` | Directorio del volumen persistente (definido por defecto en `Dockerfile`) |
| `PORT` | Inyectado automáticamente por Railway | Puerto HTTP de escucha (`server.port=${PORT:8080}`) |

### 3. Notas de Arranque y Perfiles
- Al iniciar por primera vez, `DataInitializer` carga de forma idempotente los álbumes y láminas semilla cuando `app.seed.enabled=true`.
- El perfil `prod` (`--spring.profiles.active=prod`) configura `spring.jpa.hibernate.ddl-auto=validate` para validar el esquema existente sin alterarlo.
