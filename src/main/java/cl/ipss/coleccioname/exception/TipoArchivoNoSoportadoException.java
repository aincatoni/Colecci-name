package cl.ipss.coleccioname.exception;

/**
 * Excepcion lanzada cuando el tipo MIME o extension de un archivo no es soportado (HTTP 415).
 */
public class TipoArchivoNoSoportadoException extends RuntimeException {

    /**
     * Crea una excepcion de tipo de archivo no soportado.
     *
     * @param message detalle del tipo no permitido
     */
    public TipoArchivoNoSoportadoException(String message) {
        super(message);
    }
}
