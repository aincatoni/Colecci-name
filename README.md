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

## Rutas Principales
- **Interfaz Web MVC (Thymeleaf):** `http://localhost:8080/albumes`
- **API REST (Álbumes y Láminas):** `http://localhost:8080/api/albumes`
- **Documentación Interactiva Swagger UI:** `http://localhost:8080/swagger-ui.html`
