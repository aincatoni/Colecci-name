# Catálogo de Evidencias — ColeccionaMe

> [← Volver al `README.md` principal](../../README.md) · **Demo Web MVC (Railway):** [`coleccioname-production.up.railway.app/albumes`](https://coleccioname-production.up.railway.app/albumes) · **Swagger UI:** [`coleccioname-production.up.railway.app/swagger-ui.html`](https://coleccioname-production.up.railway.app/swagger-ui.html)  
> **Proyecto:** ColeccionaMe (`cl.ipss.coleccioname`) — Examen Transversal `IF205IINF` (Desarrollo de Software Web II)  
> **Checklist asociado:** [`docs/Checklist_Pruebas.md`](../Checklist_Pruebas.md) · **Total:** **84 capturas verificadas** en 6 bloques temáticos.

---

## Índice General por Bloque Temático

| Carpeta / Bloque | Capturas | Contenido principal | Indicadores de Rúbrica |
|---|---:|---|---|
| [Fases 0–2 (`docs/capturas/`)](#1-fases-02-bootstrap-repositorios-servicios-y-validaciones-4-capturas) | 4 | Bootstrap Maven, pruebas `@DataJpaTest` de repositorios, historial Git inicial y tests de servicios/validaciones | `IL1`, `IL2`, `IL3` |
| [Fase 3 — Base (`fase_3/`)](#2-fase-3--tdd-api-mysql-hikaricp-y-swagger-8-capturas) | 8 | Suites TDD de API (`18/18` y `51/51`), preparación MySQL, arranque Maven + `ColeccionameHikariPool`, `curl` y Swagger | `IL1`, `IL3`, `IL4` |
| [Fase 3 — Postman (`fase_3/postman/`)](#3-fase-3--colección-postman-éxito-y-error-por-endpoint-36-capturas) | 36 | Cobertura completa de endpoints REST (Álbumes, Láminas, Especiales y Auditoría) con **1 caso satisfactorio y 1 erróneo por endpoint** | `IL2`, `IL3`, `IL4` |
| [Fase 4 — Web MVC Thymeleaf (`fase_4/`)](#4-fase-4--interfaz-web-mvc-thymeleaf-m-01-a-m-14-y-tdd-6868-26-capturas) | 26 | Flujos Web `M-01` a `M-14` (layout, responsive, CRUD, filtros, `+1`/`-1`, lote, faltantes/repetidas, auditoría, errores) y suite completa `68/68` | `IL2`, `IL3`, `IL4` |
| [Fase 5 — MySQL Real (`fase_5/`)](#5-fase-5--verificación-integral-en-mysql-8-real-8-capturas) | 8 | Verificación integral contra MySQL 8 real: `TC-01`, `TC-02` (idempotencia seed), `TC-13`, `TC-17b`, `TC-18`, `UI-01` Swagger y matriz `API-01` (`42/42 PASS`) | `IL1`, `IL2`, `IL3`, `IL4` |
| [Despliegue Producción (`despliegue/`)](#6-despliegue-en-producción-railway--mysql-8-2-capturas) | 2 | Topología y logs de Tomcat en Railway (`MySQL` + `coleccioname`) y aplicación desplegada en producción | `IL1`, Documentación |

---

## 1. Fases 0–2: Bootstrap, Repositorios, Servicios y Validaciones (4 capturas)

| Bootstrap y Test Inicial | Repositorios `@DataJpaTest` | Commits Fases 0 y 1 | Servicios y Validaciones |
|---|---|---|---|
| ![Bootstrap](f00_01_bootstrap_y_test.png) | ![Repositorios](f01_01_repositorios_test.png) | ![Commits](f01_02_commits_fase0_fase1.png) | ![Servicios](f02_01_servicios_validaciones_test.png) |

- [`f00_01_bootstrap_y_test.png`](f00_01_bootstrap_y_test.png)
- [`f01_01_repositorios_test.png`](f01_01_repositorios_test.png)
- [`f01_02_commits_fase0_fase1.png`](f01_02_commits_fase0_fase1.png)
- [`f02_01_servicios_validaciones_test.png`](f02_01_servicios_validaciones_test.png)

---

## 2. Fase 3 — TDD API, MySQL, HikariCP y Swagger (8 capturas)

| TDD API (`18/18`) | Suite Completa (`51/51`) | HikariCP en MySQL 8 | Swagger `GET /api/albumes/{id}` |
|---|---|---|---|
| ![TDD API](fase_3/f03_01_tdd_api_controllers_18_ok.png) | ![Suite 51](fase_3/f03_02_tdd_suite_completa_51_ok.png) | ![HikariCP](fase_3/f03_05_mysql_hikaricp_corriendo.png) | ![Swagger ID](fase_3/f03_08_swagger_get_album_id_200.png) |

- [`fase_3/f03_01_tdd_api_controllers_18_ok.png`](fase_3/f03_01_tdd_api_controllers_18_ok.png)
- [`fase_3/f03_02_tdd_suite_completa_51_ok.png`](fase_3/f03_02_tdd_suite_completa_51_ok.png)
- [`fase_3/f03_03_mysql_script_preparar.png`](fase_3/f03_03_mysql_script_preparar.png)
- [`fase_3/f03_04_mysql_arranque_maven.png`](fase_3/f03_04_mysql_arranque_maven.png)
- [`fase_3/f03_05_mysql_hikaricp_corriendo.png`](fase_3/f03_05_mysql_hikaricp_corriendo.png)
- [`fase_3/f03_06_curl_get_albumes_200.png`](fase_3/f03_06_curl_get_albumes_200.png)
- [`fase_3/f03_07_curl_get_laminas_repetidas_200.png`](fase_3/f03_07_curl_get_laminas_repetidas_200.png)
- [`fase_3/f03_08_swagger_get_album_id_200.png`](fase_3/f03_08_swagger_get_album_id_200.png)

---

## 3. Fase 3 — Colección Postman: Éxito y Error por Endpoint (36 capturas)

| Carga Masiva Lote (`200 OK`) | Lote Duplicado / Rollback (`400`) | Repetidas por Álbum (`200 OK`) | Error Tipo Numérico (`400`) |
|---|---|---|---|
| ![Lote OK](fase_3/postman/26_especiales_POST_200_carga_masiva_lote.png) | ![Lote Rollback](fase_3/postman/27_especiales_POST_400_lote_duplicados_rollback.png) | ![Repetidas Álbum](fase_3/postman/31_especiales_GET_200_repetidas_album.png) | ![Letras en Cantidad](fase_3/postman/18_laminas_POST_400_letras_en_cantidad.png) |

### Álbumes (`/api/albumes`)
- [`fase_3/postman/01_albumes_GET_200_listar.png`](fase_3/postman/01_albumes_GET_200_listar.png)
- [`fase_3/postman/02_albumes_GET_200_obtener_por_id.png`](fase_3/postman/02_albumes_GET_200_obtener_por_id.png)
- [`fase_3/postman/03_albumes_GET_404_inexistente.png`](fase_3/postman/03_albumes_GET_404_inexistente.png)
- [`fase_3/postman/04_albumes_GET_400_path_no_numerico.png`](fase_3/postman/04_albumes_GET_400_path_no_numerico.png)
- [`fase_3/postman/05_albumes_POST_201_crear.png`](fase_3/postman/05_albumes_POST_201_crear.png)
- [`fase_3/postman/06_albumes_POST_409_nombre_duplicado.png`](fase_3/postman/06_albumes_POST_409_nombre_duplicado.png)
- [`fase_3/postman/07_albumes_PUT_200_actualizar.png`](fase_3/postman/07_albumes_PUT_200_actualizar.png)
- [`fase_3/postman/08_albumes_PUT_400_nombre_vacio.png`](fase_3/postman/08_albumes_PUT_400_nombre_vacio.png)
- [`fase_3/postman/09_albumes_POST_200_subir_portada.png`](fase_3/postman/09_albumes_POST_200_subir_portada.png)
- [`fase_3/postman/10_albumes_POST_400_subir_portada_sin_archivo.png`](fase_3/postman/10_albumes_POST_400_subir_portada_sin_archivo.png)
- [`fase_3/postman/10b_albumes_POST_415_portada_txt.png`](fase_3/postman/10b_albumes_POST_415_portada_txt.png)
- [`fase_3/postman/11_albumes_DELETE_409_con_laminas_sin_forzar.png`](fase_3/postman/11_albumes_DELETE_409_con_laminas_sin_forzar.png)
- [`fase_3/postman/12_albumes_DELETE_204_eliminar_forzado.png`](fase_3/postman/12_albumes_DELETE_204_eliminar_forzado.png)

### Láminas (`/api/albumes/{albumId}/laminas`)
- [`fase_3/postman/13_laminas_GET_200_listar_por_album.png`](fase_3/postman/13_laminas_GET_200_listar_por_album.png)
- [`fase_3/postman/14_laminas_GET_200_obtener_por_id.png`](fase_3/postman/14_laminas_GET_200_obtener_por_id.png)
- [`fase_3/postman/15_laminas_GET_404_inexistente_en_album.png`](fase_3/postman/15_laminas_GET_404_inexistente_en_album.png)
- [`fase_3/postman/16_laminas_POST_201_crear_vinicius.png`](fase_3/postman/16_laminas_POST_201_crear_vinicius.png)
- [`fase_3/postman/17_laminas_POST_409_codigo_duplicado.png`](fase_3/postman/17_laminas_POST_409_codigo_duplicado.png)
- [`fase_3/postman/18_laminas_POST_400_letras_en_cantidad.png`](fase_3/postman/18_laminas_POST_400_letras_en_cantidad.png)
- [`fase_3/postman/19_laminas_PUT_200_actualizar_messi.png`](fase_3/postman/19_laminas_PUT_200_actualizar_messi.png)
- [`fase_3/postman/20_laminas_PUT_400_fecha_anterior_al_album.png`](fase_3/postman/20_laminas_PUT_400_fecha_anterior_al_album.png)
- [`fase_3/postman/21_laminas_DELETE_204_eliminar.png`](fase_3/postman/21_laminas_DELETE_204_eliminar.png)
- [`fase_3/postman/22_laminas_DELETE_404_eliminar_inexistente.png`](fase_3/postman/22_laminas_DELETE_404_eliminar_inexistente.png)
- [`fase_3/postman/23_laminas_POST_200_subir_foto_messi.png`](fase_3/postman/23_laminas_POST_200_subir_foto_messi.png)
- [`fase_3/postman/24_laminas_POST_400_subir_foto_sin_archivo.png`](fase_3/postman/24_laminas_POST_400_subir_foto_sin_archivo.png)
- [`fase_3/postman/25_laminas_DELETE_200_eliminar_foto.png`](fase_3/postman/25_laminas_DELETE_200_eliminar_foto.png)

### Funcionalidades Especiales y Auditoría
- [`fase_3/postman/26_especiales_POST_200_carga_masiva_lote.png`](fase_3/postman/26_especiales_POST_200_carga_masiva_lote.png)
- [`fase_3/postman/27_especiales_POST_400_lote_duplicados_rollback.png`](fase_3/postman/27_especiales_POST_400_lote_duplicados_rollback.png)
- [`fase_3/postman/28_especiales_PATCH_200_ajustar_cantidad_mas1.png`](fase_3/postman/28_especiales_PATCH_200_ajustar_cantidad_mas1.png)
- [`fase_3/postman/29_especiales_PATCH_400_ajustar_cantidad_negativa.png`](fase_3/postman/29_especiales_PATCH_400_ajustar_cantidad_negativa.png)
- [`fase_3/postman/30_especiales_GET_200_faltantes_album.png`](fase_3/postman/30_especiales_GET_200_faltantes_album.png)
- [`fase_3/postman/31_especiales_GET_200_repetidas_album.png`](fase_3/postman/31_especiales_GET_200_repetidas_album.png)
- [`fase_3/postman/32_especiales_GET_200_faltantes_globales.png`](fase_3/postman/32_especiales_GET_200_faltantes_globales.png)
- [`fase_3/postman/33_especiales_GET_200_repetidas_globales.png`](fase_3/postman/33_especiales_GET_200_repetidas_globales.png)
- [`fase_3/postman/34_auditoria_GET_200_consultar_bitacora.png`](fase_3/postman/34_auditoria_GET_200_consultar_bitacora.png)
- [`fase_3/postman/35_auditoria_GET_400_accion_invalida.png`](fase_3/postman/35_auditoria_GET_400_accion_invalida.png)

---

## 4. Fase 4 — Interfaz Web MVC Thymeleaf (`M-01` a `M-14`) y TDD `68/68` (26 capturas)

| Home y Menú (`M-01`) | Grilla y Filtros (`M-06`) | Auditoría Web (`M-13`) | Suite TDD `68/68` |
|---|---|---|---|
| ![Home Web](fase_4/F4-M01_home_menu.png) | ![Grilla Filtros](fase_4/F4-M06_grilla_filtros.png) | ![Auditoría Web](fase_4/F4-M13_auditoria.png) | ![Tests 68/68](fase_4/test_automaticos_02.png) |

- [`fase_4/F4-M01_home_menu.png`](fase_4/F4-M01_home_menu.png)
- [`fase_4/F4-M02_responsive.png`](fase_4/F4-M02_responsive.png)
- [`fase_4/F4-M03_album_creado_ok.png`](fase_4/F4-M03_album_creado_ok.png)
- [`fase_4/F4-M03_album_creado.png`](fase_4/F4-M03_album_creado.png)
- [`fase_4/F4-M04_album_validacion_error.png`](fase_4/F4-M04_album_validacion_error.png)
- [`fase_4/F4-M04b_album_duplicado_error.png`](fase_4/F4-M04b_album_duplicado_error.png)
- [`fase_4/F4-M05_portada_invalida_error.png`](fase_4/F4-M05_portada_invalida_error.png)
- [`fase_4/F4-M06_grilla_filtros.png`](fase_4/F4-M06_grilla_filtros.png)
- [`fase_4/F4-M07_cantidad_ok.png`](fase_4/F4-M07_cantidad_ok.png)
- [`fase_4/F4-M07b_cantidad_negativa_error.png`](fase_4/F4-M07b_cantidad_negativa_error.png)
- [`fase_4/F4-M08_lamina_foto_ok_01.png`](fase_4/F4-M08_lamina_foto_ok_01.png)
- [`fase_4/F4-M08_lamina_foto_ok.png`](fase_4/F4-M08_lamina_foto_ok.png)
- [`fase_4/F4-M09_lote_ok.png`](fase_4/F4-M09_lote_ok.png)
- [`fase_4/F4-M09_lote.png`](fase_4/F4-M09_lote.png)
- [`fase_4/F4-M09b_lote_duplicado_error.png`](fase_4/F4-M09b_lote_duplicado_error.png)
- [`fase_4/F4-M10_faltantes.png`](fase_4/F4-M10_faltantes.png)
- [`fase_4/F4-M10b_repetidas.png`](fase_4/F4-M10b_repetidas.png)
- [`fase_4/F4-M11_borrar_sin_forzar_409.png`](fase_4/F4-M11_borrar_sin_forzar_409.png)
- [`fase_4/F4-M11b_borrar_forzado_ok.png`](fase_4/F4-M11b_borrar_forzado_ok.png)
- [`fase_4/F4-M11b_borrar_forzado.png`](fase_4/F4-M11b_borrar_forzado.png)
- [`fase_4/F4-M12_error_404.png`](fase_4/F4-M12_error_404.png)
- [`fase_4/F4-M12b_error_400.png`](fase_4/F4-M12b_error_400.png)
- [`fase_4/F4-M13_auditoria.png`](fase_4/F4-M13_auditoria.png)
- [`fase_4/F4-M14_flujo_completo.png`](fase_4/F4-M14_flujo_completo.png)
- [`fase_4/test_automaticos_01.png`](fase_4/test_automaticos_01.png)
- [`fase_4/test_automaticos_02.png`](fase_4/test_automaticos_02.png)

---

## 5. Fase 5 — Verificación Integral en MySQL 8 Real (8 capturas)

| Matriz E2E MySQL (`42/42 PASS`) | Tablas e Idempotencia (`TC-02`) | Swagger UI (`UI-01`) | Flujo Web MySQL (`TC-18`) |
|---|---|---|---|
| ![API-01](fase_5/F5-API01_verificacion_endpoints_ok_error.png) | ![MySQL Tablas](fase_5/F5-TC02_mysql_tablas.png) | ![Swagger General](fase_5/F5-UI01_swagger_general.png) | ![Flujo Web MySQL](fase_5/F5-TC18_flujo_web.png) |

- [`fase_5/F5-API01_verificacion_endpoints_ok_error.png`](fase_5/F5-API01_verificacion_endpoints_ok_error.png)
- [`fase_5/F5-TC01_mvnw_test.png`](fase_5/F5-TC01_mvnw_test.png)
- [`fase_5/F5-TC02_mysql_tablas.png`](fase_5/F5-TC02_mysql_tablas.png)
- [`fase_5/F5-TC02b_hikari_log.png`](fase_5/F5-TC02b_hikari_log.png)
- [`fase_5/F5-TC13_foto_ok.png`](fase_5/F5-TC13_foto_ok.png)
- [`fase_5/F5-TC17b_auditoria_web.png`](fase_5/F5-TC17b_auditoria_web.png)
- [`fase_5/F5-TC18_flujo_web.png`](fase_5/F5-TC18_flujo_web.png)
- [`fase_5/F5-UI01_swagger_general.png`](fase_5/F5-UI01_swagger_general.png)

---

## 6. Despliegue en Producción: Railway + MySQL 8 (2 capturas)

| Topología y Logs en Railway (`MySQL` + `coleccioname`) | Aplicación Desplegada en Producción |
|---|---|
| ![Configuración Railway](despliegue/configurando_proyecto_en_railway.png) | ![App en Railway](despliegue/proyecto_desplegado_en_railway.png) |

- [`despliegue/configurando_proyecto_en_railway.png`](despliegue/configurando_proyecto_en_railway.png)
- [`despliegue/proyecto_desplegado_en_railway.png`](despliegue/proyecto_desplegado_en_railway.png)
