package cl.ipss.coleccioname.exception;

/**
 * Excepcion lanzada cuando un archivo subido es invalido, esta vacio o viola seguridad de ruta (HTTP 400).
 */
public class ArchivoInvalidoException extends RuntimeException {

    /**
     * Crea una excepcion de archivo invalido.
     *
     * @param message detalle del motivo de rechazo
     */
    public ArchivoInvalidoException(String message) {
        super(message);
    }
}
