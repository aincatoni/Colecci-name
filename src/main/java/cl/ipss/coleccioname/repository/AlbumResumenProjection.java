package cl.ipss.coleccioname.repository;

/**
 * Proyeccion agregada con las estadisticas de avance de un album.
 */
public interface AlbumResumenProjection {

    /**
     * Identificador del album.
     *
     * @return ID del album
     */
    Long getAlbumId();

    /**
     * Cantidad total de laminas registradas en el album.
     *
     * @return total de laminas
     */
    Long getTotalLaminas();

    /**
     * Cantidad de laminas distintas que el coleccionista posee ({@code cantidad >= 1}).
     *
     * @return cantidad de laminas tenidas
     */
    Long getTenidas();

    /**
     * Cantidad de laminas faltantes ({@code cantidad == 0}).
     *
     * @return cantidad de laminas faltantes
     */
    Long getFaltantes();

    /**
     * Cantidad de laminas distintas que tienen al menos una repetida ({@code cantidad >= 2}).
     *
     * @return cantidad de laminas con repetidas
     */
    Long getConRepetidas();

    /**
     * Suma total de ejemplares repetidos ({@code cantidad - 1} por cada lamina con repetidas).
     *
     * @return total de ejemplares repetidos
     */
    Long getTotalEjemplaresRepetidos();
}
