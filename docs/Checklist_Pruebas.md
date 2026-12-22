# Checklist de Pruebas por Fase — ColeccionaMe

## Cómo usar este documento

Flujo de trabajo: Antigravity termina de implementar una fase, el usuario ejecuta las pruebas de su sección y marca cada resultado. Si algo falla, se corrige antes de pasar a la siguiente fase.

- **Resultado:** `OK` / `FALLA` / `N/A`. Si falla, anota qué viste en la columna de observaciones o al margen.
- **Evidencias:** guárdalas en `coleccioname/docs/capturas/` en formato PNG con **el nombre exacto** de la columna "Evidencia" (listado sin `.png` para copiarlo más fácil).
- **Convención de nombres:** `F{fase}-{ID}_{descripcion}` (guardadas como `.png`).
- Las capturas de éxito y de error van por separado (`_ok` / `_error`).

| Fase | Estado | Sección |
|---|---|---|
| 0–3 | Implementadas y con tests automáticos | — (cubiertas por `./mvnw test`) |
| 4 — Web MVC + Thymeleaf | Completada y verificada (68/68 tests + M-01 a M-14 OK) | [Fase 4](#fase-4--web-mvc--thymeleaf) |
| 5 — Verificación en MySQL real | Completada y verificada (68/68 tests + MySQL real TC-01 a TC-19, API-01, UI-01 OK) | [Fase 5](#fase-5--verificación-integral-en-mysql-real) |
| 6 — Informe PDF y ZIP | Pendiente | [Fase 6](#fase-6--informe-pdf-y-empaquetado) |

## Paso común: suite automatizada (toda fase)

```bash
cd coleccioname && ./mvnw test
```

- [x] Debe dar 0 fallos y 0 omitidos antes de probar a mano cualquier fase.

---

## Fase 4 — Web MVC + Thymeleaf

Cubre RF-03 a RF-11 desde el navegador. Los casos finos (validaciones, rollback, conflictos, PRG) ya los cubren `AlbumWebControllerTest`, `LaminaWebControllerTest`, `AuditoriaWebControllerTest` y los tests de servicio. Aquí solo va lo visual y el flujo real.

**Preparación:** `./mvnw spring-boot:run` y abrir <http://localhost:8080/>. Ten a mano una imagen PNG o JPG pequeña y un `.txt`.

**Datos del seed:** álbum Mundial 2026 con `ARG-10`(3), `CHI-01`(0), `CHI-07`(1), `BRA-09`(4), `ESP-16`(1) y `FRA-07`(0), más un álbum de campeonato con `UCH-10`(1).

| ID | Qué probar | Resultado esperado | Evidencia (nombre del archivo) | Resultado |
|---|---|---|---|---|
| M-01 | Abrir `/` y recorrer el menú (Álbumes, Faltantes, Repetidas, Auditoría) | Estilos cargados, mismo layout en todas las páginas, sin recursos externos ni 404 en la consola | `F4-M01_home_menu` | OK |
| M-02 | Reducir el ancho de la ventana y navegar con Tab | El layout se adapta, el foco es visible y las imágenes tienen `alt` | `F4-M02_responsive` | OK |
| M-03 | Crear un álbum con portada PNG/JPG | Redirige a la lista o al detalle, muestra el flash de éxito y se ve la portada. F5 no reenvía el POST | `F4-M03_album_creado_ok` | OK |
| M-04 | Enviar el formulario de álbum vacío y luego con nombre duplicado | Errores en español junto a cada campo, sin perder lo escrito | `F4-M04_album_validacion_error` (vacío) y `F4-M04b_album_duplicado_error` | OK |
| M-05 | Subir un `.txt` como portada | Mensaje amigable, sin página técnica | `F4-M05_portada_invalida_error` | OK |
| M-06 | En el detalle del álbum, filtrar por sección (`Chile`) y por texto (`messi`) | La grilla filtra correctamente. Al limpiar el filtro vuelve la lista completa | `F4-M06_grilla_filtros` | OK |
| M-07 | Botón `+1` y luego `-1` en una lámina. Después `-1` en `CHI-01` (cantidad 0) | Sube y baja con flash. En cantidad 0 el rechazo es amigable y el valor no cambia | `F4-M07_cantidad_ok` y `F4-M07b_cantidad_negativa_error` | OK |
| M-08 | Crear una lámina con foto | La foto se ve en la grilla | `F4-M08_lamina_foto_ok` | OK |
| M-09 | Lote válido, y luego un lote con un código duplicado | El válido muestra creadas y actualizadas. El duplicado da error y no cambia nada. El texto del textarea se conserva | `F4-M09_lote_ok` y `F4-M09b_lote_duplicado_error` | OK |
| M-10 | `/faltantes` y `/repetidas` (globales y por álbum) | Faltantes: solo cantidad 0 (`CHI-01`, `FRA-07`). Repetidas: cantidad ≥ 2 con `cantidad - 1` y el total | `F4-M10_faltantes` y `F4-M10b_repetidas` | OK |
| M-11 | Eliminar un álbum con láminas: primero sin `forzar`, luego con `forzar` | Pantalla de confirmación. Sin `forzar`, 409 amigable. Con `forzar`, se borra y muestra el flash | `F4-M11_borrar_sin_forzar_409` y `F4-M11b_borrar_forzado_ok` | OK |
| M-12 | Abrir `/albumes/99999` y `/albumes/abc` | Páginas 404 y 400 amigables, con layout, botón de volver y sin stacktrace | `F4-M12_error_404` y `F4-M12b_error_400` | OK |
| M-13 | `/auditoria` y filtrar por acción | Muestra los eventos de lo anterior (`CREAR`, `CARGA_MASIVA`, `ACTUALIZAR_CANTIDAD`, `SUBIR_FOTO`, `ELIMINAR`) | `F4-M13_auditoria` | OK |
| M-14 | Flujo completo (TC-18): álbum nuevo, lote de 5 láminas, una con foto, ajustes `+1`/`-1`, faltantes y repetidas, auditoría, borrado con `forzar` | Todo sin errores. Flash en cada paso y un evento de auditoría por acción | `F4-M14_flujo_completo` (la captura final de auditoría) | OK |

**Cierre Fase 4**
- [x] `./mvnw test` en verde.
- [x] M-01 a M-14 en OK (o falla documentada y corregida).
- [x] Capturas guardadas en `docs/capturas/`.

---

## Fase 5 — Verificación integral en MySQL real

Se prueba el sistema de punta a punta contra MySQL 8 real, con **Swagger UI**, **Postman o `peticiones.http`** y el **navegador**. Las capturas deben mostrar **1 caso satisfactorio y 1 erróneo por cada endpoint**.

**Preparación**
- [x] MySQL 8 corriendo y `mysql -u root < sql/01_preparar_mysql.sql` ejecutado.
- [x] `./mvnw spring-boot:run` con el perfil MySQL. En el log debe verse `ColeccionameHikariPool`.
- [x] Tablas creadas: `albumes`, `laminas`, `auditoria_eventos`.

| ID | Qué probar | Herramienta | Resultado esperado | Evidencia (nombre del archivo) | Resultado |
|---|---|---|---|---|---|
| TC-01 | `./mvnw test` | Terminal | 100% en verde, 0 fallos y 0 omitidos | `F5-TC01_mvnw_test` | OK |
| TC-02 | `SHOW TABLES` y `SELECT` en `coleccioname_db`. Reiniciar la app | MySQL + terminal | 3 tablas, y el seed no se duplica al reiniciar | `F5-TC02_mysql_tablas` y `F5-TC02b_hikari_log` | OK |
| TC-03 | Crear y listar álbum (`POST` y `GET /api/albumes`) | Swagger | `201` y luego `200` con resumen | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/01` y `05` | OK |
| TC-04 | Nombre de álbum duplicado | Swagger | `409` con `ApiErrorResponse` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/06` | OK |
| TC-05 | Crear lámina individual | Swagger | `201` con estado derivado correcto | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/16` | OK |
| TC-06 | Código de lámina duplicado en el mismo álbum | Swagger | `409` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/17` | OK |
| TC-07 | Fecha de lámina anterior a la del álbum | Swagger | `400` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/20` | OK |
| TC-08 | Carga masiva `/lote` (`CREAR_O_SUMAR`) | Swagger | `200` con conteo de creadas y actualizadas | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/26` | OK |
| TC-09 | Lote con código duplicado en el payload | Swagger | `400` y rollback total. Verifica en MySQL que no cambió nada | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/27` | OK |
| TC-10 | `PATCH .../cantidad` con `delta +1` y luego `-99` | Swagger | `200` y luego `400` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/28` y `29` | OK |
| TC-11 | Faltantes por álbum | Swagger | `200` solo con cantidad 0 y `totalFaltantes` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/30` | OK |
| TC-12 | Repetidas por álbum | Swagger | `200` con `cantidadTotal`, `cantidadRepetidas` y `totalEjemplaresRepetidos` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/31` | OK |
| TC-13 | Subir foto válida y abrir `/uploads/...` | Swagger + navegador | `200` con `imagenUrl` y la imagen se ve | `F5-TC13_foto_ok` | OK |
| TC-14 | Subir un `.txt` o un archivo vacío como foto | Swagger | `415` o `400` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/10b` y `24` | OK |
| TC-15 | `DELETE /api/albumes/1` y luego con `?forzar=true` | Swagger | `409` y luego `204` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/11` y `12` | OK |
| TC-16 | `GET /api/albumes/99999` | Swagger | `404` con `ApiErrorResponse` | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/03` | OK |
| TC-17 | `GET /api/auditoria` y `/auditoria` | Swagger + navegador | Eventos cronológicos | `F5-TC17b_auditoria_web` + `fase_3/postman/34` | OK |
| TC-18 | Flujo web completo contra MySQL (igual que M-14) | Navegador | Todo sin errores, con flash y auditoría | `F5-TC18_flujo_web` | OK |
| TC-19 | Letras en campo numérico (`"cantidad": "abc"`) y `GET /api/albumes/abc` | Swagger | `400` con mensaje en español en `erroresPorCampo`, sin traza | `F5-API01_verificacion_endpoints_ok_error` + `fase_3/postman/04` y `18` | OK |
| API-01 | Ejecutar `peticiones.http` o la colección Postman completa | Postman o `.http` | Todas las respuestas coinciden con lo esperado | `F5-API01_verificacion_endpoints_ok_error` | OK |
| UI-01 | Abrir `/swagger-ui.html` | Navegador | Muestra todos los endpoints agrupados | `F5-UI01_swagger_general` | OK |

**Cierre Fase 5**
- [x] TC-01 a TC-19 en OK.
- [x] Hay una captura de éxito y una de error por cada endpoint.
- [x] El seed no se duplica tras reiniciar.

---

## Fase 6 — Informe PDF y empaquetado

Aquí no se prueba código. Se revisa que la entrega cumpla el formato.

| ID | Qué revisar | Resultado esperado | Evidencia | Resultado |
|---|---|---|---|---|
| E-01 | PDF del informe | De 5 a 10 páginas, Arial 12, interlineado 1,15, texto justificado y páginas numeradas | — (revisión visual del PDF) | |
| E-02 | Portada | Logo IPSS, título, `IF205IINF`, sección 51, docente e integrantes | — | |
| E-03 | Estructura | Índice, introducción, desarrollo (4.1 a 4.6), conclusión y bibliografía APA | — | |
| E-04 | Capturas en el informe | Legibles, con 1 de éxito y 1 de error por endpoint, más TDD, MySQL y vistas web | — | |
| E-05 | Matriz de trazabilidad | RF-01 a RF-12 con endpoint, ruta web, test y captura | — | |
| E-06 | ZIP | `EXT_G06_CORTES_AIN.ALARCON_PIA.zip` con el código exportado vía `git archive` y el PDF. Sin `.git/`, `target/` ni capturas temporales | — | |
| E-07 | El proyecto del ZIP | Descomprimido en otra carpeta, `./mvnw test` pasa | — | |
| E-08 | Entrega | Subir antes del viernes 25 de diciembre | — | |
