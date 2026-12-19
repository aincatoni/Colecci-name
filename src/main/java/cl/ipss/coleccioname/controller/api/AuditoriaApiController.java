package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.response.ApiErrorResponse;
import cl.ipss.coleccioname.dto.response.AuditoriaResponse;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para la consulta en tiempo real de la bitacora de auditoria.
 */
@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@Tag(name = "Auditoría", description = "Consulta en tiempo real de la bitácora transaccional de eventos")
public class AuditoriaApiController {

    private final AuditoriaService auditoriaService;

    /**
     * Consulta los eventos de auditoria ordenados desde el mas reciente con filtros opcionales.
     *
     * @param entidad nombre de entidad opcional ({@code Album} o {@code Lamina})
     * @param accion  tipo de accion opcional
     * @param albumId identificador del album relacionado opcional
     * @return lista cronologica descendente de eventos
     */
    @GetMapping
    @Operation(summary = "Consultar auditoría", description = "Lista los eventos registrados en tiempo real, ordenados descendentemente, con filtros opcionales por entidad, acción y álbum.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Eventos de auditoría obtenidos correctamente"),
            @ApiResponse(responseCode = "400", description = "Parámetro de filtro con formato o valor inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<AuditoriaResponse>> listar(
            @Parameter(description = "Filtro por entidad afectada (Album o Lamina)")
            @RequestParam(required = false) String entidad,
            @Parameter(description = "Filtro por acción auditada")
            @RequestParam(required = false) AccionAuditoria accion,
            @Parameter(description = "Filtro por identificador de álbum", example = "1")
            @RequestParam(required = false) Long albumId) {
        return ResponseEntity.ok(auditoriaService.listar(entidad, accion, albumId));
    }
}
