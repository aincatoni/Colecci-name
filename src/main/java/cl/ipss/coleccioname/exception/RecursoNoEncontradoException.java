package cl.ipss.coleccioname.exception;

/**
 * Excepcion lanzada cuando no se encuentra un recurso solicitado (HTTP 404).
 */
public class RecursoNoEncontradoException extends RuntimeException {

    /**
     * Crea una nueva excepcion con el mensaje descriptivo.
     *
     * @param message descripcion del recurso no encontrado
     */
    public RecursoNoEncontradoException(String message) {
        super(message);
    }
}
