package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.ModoCargaLote;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Resultado consolidado de una operacion de carga masiva de laminas.
 */
@Getter
@Builder
public class LoteResultadoResponse {

    private Long albumId;
    private ModoCargaLote modo;
    private int totalProcesadas;
    private int creadas;
    private int actualizadas;
    private List<LaminaResponse> laminas;
}
