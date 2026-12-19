package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.AjusteCantidadRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.dto.response.ApiErrorResponse;
import cl.ipss.coleccioname.dto.response.FaltantesResponse;
import cl.ipss.coleccioname.dto.response.LaminaResponse;
import cl.ipss.coleccioname.dto.response.LoteResultadoResponse;
import cl.ipss.coleccioname.dto.response.RepetidasResponse;
import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.service.LaminaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para la gestion de laminas por album, carga masiva atomica,
 * ajuste rapido de cantidad, fotos opcionales y listados de faltantes y repetidas.
 */
@RestController
@RequestMapping("/api/albumes/{albumId}/laminas")
@RequiredArgsConstructor
@Tag(name = "Láminas por Álbum", description = "CRUD de láminas, carga masiva atómica, ajuste de cantidad, fotos opcionales y listados de faltantes/repetidas por álbum")
public class LaminaApiController {

    private static final String ORIGEN_API = "API";

    private final LaminaService laminaService;

    /**
     * Lista las laminas de un album aplicando filtros opcionales combinados.
     *
     * @param albumId identificador del album
     * @param estado  estado derivado opcional ({@code FALTANTE}, {@code TENIDA}, {@code REPETIDA})
     * @param tipo    tipo de lamina opcional
     * @param seccion fragmento opcional de seccion
     * @param q       texto de busqueda en codigo o nombre
     * @return lista de laminas coincidentes
     */
    @GetMapping
    @Operation(summary = "Listar láminas de un álbum", description = "Lista las láminas de un álbum con filtros opcionales por estado, tipo, sección y texto libre.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente"),
            @ApiResponse(responseCode = "400", description = "Parámetro de filtro o identificador inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<LaminaResponse>> listar(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Filtro por estado derivado")
            @RequestParam(required = false) EstadoLamina estado,
            @Parameter(description = "Filtro por tipo de lámina")
            @RequestParam(required = false) TipoLamina tipo,
            @Parameter(description = "Filtro parcial por sección")
            @RequestParam(required = false) String seccion,
            @Parameter(description = "Búsqueda parcial en código o nombre")
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(laminaService.listarPorAlbum(albumId, estado, tipo, seccion, q));
    }

    /**
     * Obtiene el detalle de una lamina verificando su pertenencia al album.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @return detalle de la lamina
     */
    @GetMapping("/{laminaId}")
    @Operation(summary = "Obtener lámina por ID", description = "Obtiene el detalle de una lámina verificando que pertenezca al álbum indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lámina encontrada"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada en el álbum",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> obtenerPorId(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId) {
        return ResponseEntity.ok(laminaService.obtenerPorId(albumId, laminaId));
    }

    /**
     * Crea una nueva lamina dentro de un album.
     *
     * @param albumId identificador del album
     * @param request datos de la lamina
     * @return lamina creada con cabecera {@code Location}
     */
    @PostMapping
    @Operation(summary = "Crear lámina", description = "Registra una nueva lámina dentro de un álbum validando código único y fecha respecto al álbum.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Lámina creada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha anterior al álbum",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe una lámina con ese código en el álbum",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> crear(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Valid @RequestBody LaminaRequest request) {
        LaminaResponse creada = laminaService.crear(albumId, request, ORIGEN_API);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(location).body(creada);
    }

    /**
     * Actualiza los datos y cantidad de una lamina existente dentro de un album.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param request  datos actualizados
     * @return lamina actualizada
     */
    @PutMapping("/{laminaId}")
    @Operation(summary = "Actualizar lámina", description = "Actualiza los datos y cantidad de una lámina perteneciente al álbum.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lámina actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o regla de negocio incumplida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código duplicado en el álbum o conflicto de concurrencia",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> actualizar(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId,
            @Valid @RequestBody LaminaRequest request) {
        return ResponseEntity.ok(laminaService.actualizar(albumId, laminaId, request, ORIGEN_API));
    }

    /**
     * Elimina una lamina del album y su foto local si existe.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @return respuesta sin contenido ({@code 204 No Content})
     */
    @DeleteMapping("/{laminaId}")
    @Operation(summary = "Eliminar lámina", description = "Elimina una lámina del álbum y borra su imagen local si existe.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Lámina eliminada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId) {
        laminaService.eliminar(albumId, laminaId, ORIGEN_API);
        return ResponseEntity.noContent().build();
    }

    /**
     * Procesa una carga masiva atomica de laminas sobre un album.
     *
     * @param albumId identificador del album
     * @param request listado de laminas y modo de carga
     * @return resumen con conteos de creadas/actualizadas y detalle procesado
     */
    @PostMapping("/lote")
    @Operation(summary = "Carga masiva de láminas", description = "Procesa un listado de láminas en una única transacción atómica (CREAR_O_SUMAR, SOLO_CREAR o REEMPLAZAR_CANTIDAD).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lote procesado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Payload inválido, códigos duplicados en el lote o fecha inválida (rollback completo)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto en modo SOLO_CREAR por lámina existente (rollback completo)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LoteResultadoResponse> cargarLote(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Valid @RequestBody LaminaLoteRequest request) {
        return ResponseEntity.ok(laminaService.cargarLote(albumId, request, ORIGEN_API));
    }

    /**
     * Ajusta rapidamente la cantidad poseida de una lamina mediante {@code delta} o {@code cantidad} absoluta.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param request  parametros del ajuste
     * @return lamina actualizada con su estado derivado
     */
    @PatchMapping("/{laminaId}/cantidad")
    @Operation(summary = "Ajustar cantidad de lámina", description = "Incrementa/decrementa con 'delta' (+1/-1) o establece una 'cantidad' absoluta (>= 0).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cantidad ajustada correctamente"),
            @ApiResponse(responseCode = "400", description = "Ajuste inválido o cantidad resultante negativa",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> ajustarCantidad(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId,
            @Valid @RequestBody AjusteCantidadRequest request) {
        return ResponseEntity.ok(laminaService.ajustarCantidad(albumId, laminaId, request, ORIGEN_API));
    }

    /**
     * Sube o reemplaza la foto opcional de una lamina mediante {@code multipart/form-data}.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param archivo  archivo de imagen (JPG, PNG o WEBP, maximo 5 MB)
     * @return lamina actualizada con la nueva {@code imagenUrl}
     */
    @PostMapping(value = "/{laminaId}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir foto de lámina", description = "Carga o reemplaza la fotografía opcional de la lámina (JPG, PNG o WEBP, máx. 5 MB).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Foto cargada correctamente"),
            @ApiResponse(responseCode = "400", description = "Archivo vacío o inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "413", description = "El archivo supera el tamaño máximo permitido (5 MB)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "415", description = "Formato de archivo no soportado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> subirFoto(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId,
            @Parameter(description = "Archivo de imagen JPG, PNG o WEBP")
            @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.ok(laminaService.subirFoto(albumId, laminaId, archivo, ORIGEN_API));
    }

    /**
     * Elimina la foto opcional de una lamina sin borrar el registro de la lamina.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @return lamina actualizada con {@code imagenUrl = null}
     */
    @DeleteMapping("/{laminaId}/foto")
    @Operation(summary = "Eliminar foto de lámina", description = "Quita la fotografía opcional de una lámina sin eliminar la lámina.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Foto eliminada correctamente"),
            @ApiResponse(responseCode = "404", description = "Álbum o lámina no encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<LaminaResponse> eliminarFoto(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Identificador numérico de la lámina", example = "1")
            @PathVariable Long laminaId) {
        return ResponseEntity.ok(laminaService.eliminarFoto(albumId, laminaId, ORIGEN_API));
    }

    /**
     * Lista las laminas faltantes ({@code cantidad == 0}) de un album especifico.
     *
     * @param albumId identificador del album
     * @return resumen y listado de faltantes del album
     */
    @GetMapping("/faltantes")
    @Operation(summary = "Listar láminas faltantes del álbum", description = "Devuelve todas las láminas con cantidad == 0 de un álbum y su total.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de faltantes obtenido correctamente"),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<FaltantesResponse> listarFaltantes(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.listarFaltantesPorAlbum(albumId));
    }

    /**
     * Lista las laminas repetidas ({@code cantidad >= 2}) de un album con conteo y total acumulado.
     *
     * @param albumId identificador del album
     * @return resumen y listado de repetidas del album
     */
    @GetMapping("/repetidas")
    @Operation(summary = "Listar láminas repetidas del álbum", description = "Devuelve las láminas con cantidad >= 2 incluyendo cantidadRepetidas (cantidad - 1) y total acumulado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de repetidas obtenido correctamente"),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<RepetidasResponse> listarRepetidas(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.listarRepetidasPorAlbum(albumId));
    }
}
