package cl.ipss.coleccioname.dto.request;

import cl.ipss.coleccioname.model.ModoCargaLote;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Solicitud de carga masiva atomica de un listado de laminas en un album.
 */
@Getter
@Setter
public class LaminaLoteRequest {

    private ModoCargaLote modo = ModoCargaLote.CREAR_O_SUMAR;

    @Valid
    @NotEmpty(message = "El listado de laminas no puede estar vacio")
    @Size(max = 500, message = "El lote no puede superar las 500 laminas por operacion")
    private List<LaminaLoteItemRequest> laminas = new ArrayList<>();
}
