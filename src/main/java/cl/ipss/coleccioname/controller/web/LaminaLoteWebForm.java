package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.model.ModoCargaLote;
import lombok.Getter;
import lombok.Setter;

/**
 * Objeto de respaldo para el formulario web de carga masiva de laminas por texto estructurado.
 */
@Getter
@Setter
public class LaminaLoteWebForm {

    private ModoCargaLote modo = ModoCargaLote.CREAR_O_SUMAR;

    private String lineasTexto;
}
