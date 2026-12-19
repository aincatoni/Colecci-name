package cl.ipss.coleccioname.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/**
 * Solicitud para ajustar la cantidad de ejemplares de una lamina por incremento/decremento ({@code delta})
 * o por valor absoluto ({@code cantidad}).
 */
@Getter
@Setter
public class AjusteCantidadRequest {

    private Integer delta;

    @Min(value = 0, message = "La cantidad no puede ser negativa")
    private Integer cantidad;
}
