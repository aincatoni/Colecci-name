package cl.ipss.coleccioname.exception;

import lombok.Getter;

/**
 * Excepcion lanzada cuando una operacion incumple una regla de negocio o validacion de dominio (HTTP 400).
 */
@Getter
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    /**
     * Crea una excepcion de regla de negocio sin campo especifico.
     *
     * @param message descripcion del error
     */
    public ReglaNegocioException(String message) {
        super(message);
        this.campo = null;
    }

    /**
     * Crea una excepcion de regla de negocio asociada a un campo especifico.
     *
     * @param campo   nombre del campo afectado
     * @param message descripcion del error
     */
    public ReglaNegocioException(String campo, String message) {
        super(message);
        this.campo = campo;
    }
}
