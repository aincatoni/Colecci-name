package cl.ipss.coleccioname.model;

/**
 * Estado derivado de posesion de una lamina segun su cantidad disponible.
 */
public enum EstadoLamina {
    /** Cantidad igual a 0: el coleccionista aun no posee la lamina. */
    FALTANTE,
    /** Cantidad igual a 1: el coleccionista posee exactamente un ejemplar. */
    TENIDA,
    /** Cantidad mayor o igual a 2: el coleccionista posee ejemplares repetidos. */
    REPETIDA
}
