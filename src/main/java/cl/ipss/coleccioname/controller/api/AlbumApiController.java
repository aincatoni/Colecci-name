package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.dto.response.ApiErrorResponse;
import cl.ipss.coleccioname.service.AlbumService;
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
 * Controlador REST para la gestion CRUD de albumes de laminas, resumen estadistico y portada.
 */
@RestController
@RequestMapping("/api/albumes")
@RequiredArgsConstructor
@Tag(name = "Álbumes", description = "Gestión CRUD de álbumes de láminas, resumen de avance y carga de portada")
public class AlbumApiController {

    private static final String ORIGEN_API = "API";

    private final AlbumService albumService;

    /**
     * Lista todos los albumes registrados con su resumen estadistico y filtro opcional por nombre.
     *
     * @param nombre filtro parcial opcional insensible a mayusculas sobre el nombre del album
     * @return lista de albumes con su resumen
     */
    @GetMapping
    @Operation(summary = "Listar álbumes", description = "Obtiene todos los álbumes con su resumen de progreso. Permite filtrar por nombre.")
    @ApiResponse(responseCode = "200", description = "Listado de álbumes obtenido correctamente")
    public ResponseEntity<List<AlbumResponse>> listar(
            @Parameter(description = "Filtro parcial opcional por nombre de álbum")
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(albumService.listar(nombre));
    }

    /**
     * Obtiene el detalle completo y resumen de un album por su identificador.
     *
     * @param albumId identificador del album
     * @return detalle del album solicitado
     */
    @GetMapping("/{albumId}")
    @Operation(summary = "Obtener álbum por ID", description = "Devuelve el detalle completo de un álbum y su resumen estadístico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Álbum encontrado"),
            @ApiResponse(responseCode = "400", description = "Identificador de álbum inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AlbumResponse> obtenerPorId(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId) {
        return ResponseEntity.ok(albumService.obtenerPorId(albumId));
    }

    /**
     * Crea un nuevo album validando unicidad de nombre y reglas de dominio.
     *
     * @param request datos del album a crear
     * @return album creado con cabecera {@code Location}
     */
    @PostMapping
    @Operation(summary = "Crear álbum", description = "Registra un nuevo álbum validando unicidad de nombre y fecha de lanzamiento.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Álbum creado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos en la solicitud",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un álbum con ese nombre",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AlbumResponse> crear(@Valid @RequestBody AlbumRequest request) {
        AlbumResponse creado = albumService.crear(request, ORIGEN_API);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    /**
     * Actualiza los datos de un album existente.
     *
     * @param albumId identificador del album
     * @param request nuevos datos del album
     * @return album actualizado con su resumen
     */
    @PutMapping("/{albumId}")
    @Operation(summary = "Actualizar álbum", description = "Actualiza los datos de un álbum existente validando unicidad de nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Álbum actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos o identificador inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de nombre duplicado o concurrencia",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AlbumResponse> actualizar(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Valid @RequestBody AlbumRequest request) {
        return ResponseEntity.ok(albumService.actualizar(albumId, request, ORIGEN_API));
    }

    /**
     * Elimina un album. Si posee laminas asociadas y {@code forzar} es {@code false},
     * responde {@code 409 Conflict} para proteger la integridad referencial.
     *
     * @param albumId identificador del album
     * @param forzar  {@code true} para confirmar eliminacion en cascada de sus laminas
     * @return respuesta sin contenido ({@code 204 No Content})
     */
    @DeleteMapping("/{albumId}")
    @Operation(summary = "Eliminar álbum", description = "Elimina un álbum vacío. Si tiene láminas asociadas requiere ?forzar=true.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Álbum eliminado correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "El álbum tiene láminas asociadas y no se indicó forzar=true",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Confirma el borrado en cascada cuando el álbum posee láminas")
            @RequestParam(defaultValue = "false") boolean forzar) {
        albumService.eliminar(albumId, forzar, ORIGEN_API);
        return ResponseEntity.noContent().build();
    }

    /**
     * Sube o reemplaza la imagen de portada de un album mediante {@code multipart/form-data}.
     *
     * @param albumId identificador del album
     * @param archivo archivo de imagen (JPG, PNG o WEBP, maximo 5 MB)
     * @return album actualizado con la nueva {@code imagenUrl}
     */
    @PostMapping(value = "/{albumId}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir portada de álbum", description = "Carga o reemplaza la imagen de portada del álbum (JPG, PNG o WEBP, máx. 5 MB).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Portada actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Archivo vacío o inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Álbum no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "413", description = "El archivo supera el tamaño máximo permitido (5 MB)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "415", description = "Formato de imagen no soportado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AlbumResponse> subirPortada(
            @Parameter(description = "Identificador numérico del álbum", example = "1")
            @PathVariable Long albumId,
            @Parameter(description = "Archivo de imagen JPG, PNG o WEBP")
            @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.ok(albumService.subirPortada(albumId, archivo, ORIGEN_API));
    }
}
