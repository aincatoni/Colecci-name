package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.response.FaltantesResponse;
import cl.ipss.coleccioname.dto.response.RepetidasResponse;
import cl.ipss.coleccioname.service.LaminaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para consultas globales de laminas faltantes y repetidas en todos los albumes.
 */
@RestController
@RequestMapping("/api/laminas")
@RequiredArgsConstructor
@Tag(name = "Láminas Globales", description = "Consultas consolidadas de láminas faltantes y repetidas en todos los álbumes")
public class LaminaGlobalApiController {

    private final LaminaService laminaService;

    /**
     * Lista globalmente todas las laminas faltantes ({@code cantidad == 0}) en todos los albumes.
     *
     * @return resumen consolidado de faltantes globales
     */
    @GetMapping("/faltantes")
    @Operation(summary = "Listar faltantes globales", description = "Consolida todas las láminas con cantidad == 0 en todos los álbumes.")
    @ApiResponse(responseCode = "200", description = "Listado global de faltantes obtenido correctamente")
    public ResponseEntity<FaltantesResponse> listarFaltantesGlobales() {
        return ResponseEntity.ok(laminaService.listarFaltantesGlobales());
    }

    /**
     * Lista globalmente todas las laminas repetidas ({@code cantidad >= 2}) en todos los albumes.
     *
     * @return resumen consolidado de repetidas globales
     */
    @GetMapping("/repetidas")
    @Operation(summary = "Listar repetidas globales", description = "Consolida todas las láminas con cantidad >= 2 en todos los álbumes con conteo y total acumulado.")
    @ApiResponse(responseCode = "200", description = "Listado global de repetidas obtenido correctamente")
    public ResponseEntity<RepetidasResponse> listarRepetidasGlobales() {
        return ResponseEntity.ok(laminaService.listarRepetidasGlobales());
    }
}
