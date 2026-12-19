package cl.ipss.coleccioname.dto.request;

import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.validation.CodigoLaminaValido;
import cl.ipss.coleccioname.validation.FechaLanzamientoValida;
import cl.ipss.coleccioname.validation.ImagenUrlValida;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Elemento individual dentro de una solicitud de carga masiva de laminas ({@link LaminaLoteRequest}).
 */
@Getter
@Setter
public class LaminaLoteItemRequest {

    @NotBlank(message = "El codigo de la lamina es obligatorio")
    @CodigoLaminaValido
    private String codigo;

    @Min(value = 1, message = "El numero de orden debe ser mayor o igual a 1")
    private Integer numeroOrden;

    @NotBlank(message = "El nombre de la lamina es obligatorio")
    @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
    private String nombre;

    @NotNull(message = "El tipo de lamina es obligatorio")
    private TipoLamina tipoLamina;

    @Size(max = 80, message = "La seccion no puede superar los 80 caracteres")
    private String seccion;

    @FechaLanzamientoValida
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaLanzamiento;

    @ImagenUrlValida
    @Size(max = 500, message = "La URL de imagen no puede superar los 500 caracteres")
    private String imagenUrl;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 0, message = "La cantidad no puede ser negativa")
    private Integer cantidad = 0;
}
