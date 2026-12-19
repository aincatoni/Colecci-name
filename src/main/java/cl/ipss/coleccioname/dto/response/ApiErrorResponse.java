package cl.ipss.coleccioname.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

/**
 * Contrato uniforme de respuesta de error para todos los endpoints {@code /api/**}.
 */
@Getter
@Builder
public class ApiErrorResponse {

    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
    @Builder.Default
    private Map<String, String> erroresPorCampo = Collections.emptyMap();
}
