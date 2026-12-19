package cl.ipss.coleccioname.exception;

/**
 * Excepcion lanzada ante conflictos de unicidad o integridad referencial de negocio (HTTP 409).
 */
public class ConflictoNegocioException extends RuntimeException {

    /**
     * Crea una nueva excepcion de conflicto de negocio.
     *
     * @param message descripcion del conflicto
     */
    public ConflictoNegocioException(String message) {
        super(message);
    }
}
