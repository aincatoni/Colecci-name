package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.model.Album;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la gestion de entidades {@link Album} y sus resumenes estadisticos.
 */
public interface AlbumRepository extends JpaRepository<Album, Long> {

    /**
     * Verifica si existe un album con el nombre indicado (insensible a mayusculas).
     *
     * @param nombre nombre a validar
     * @return {@code true} si ya existe
     */
    boolean existsByNombreIgnoreCase(String nombre);

    /**
     * Verifica si existe otro album distinto al {@code id} dado con el mismo nombre.
     *
     * @param nombre nombre a validar
     * @param id     identificador del album excluido
     * @return {@code true} si existe duplicado
     */
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    /**
     * Busca un album por nombre exacto ignorando mayusculas y minusculas.
     *
     * @param nombre nombre del album
     * @return album encontrado, si existe
     */
    Optional<Album> findByNombreIgnoreCase(String nombre);

    /**
     * Lista todos los albumes ordenados por identificador ascendente.
     *
     * @return listado de albumes
     */
    List<Album> findAllByOrderByIdAsc();

    /**
     * Busca albumes cuyo nombre contenga el texto indicado (insensible a mayusculas).
     *
     * @param nombre fragmento de nombre a buscar
     * @return listado de albumes coincidentes
     */
    List<Album> findByNombreContainingIgnoreCaseOrderByIdAsc(String nombre);

    /**
     * Obtiene un album cargando de forma ansiosa su coleccion de laminas mediante {@link EntityGraph}.
     *
     * @param id identificador del album
     * @return album con sus laminas inicializadas, si existe
     */
    @EntityGraph(attributePaths = "laminas")
    @Query("SELECT a FROM Album a WHERE a.id = :id")
    Optional<Album> findConLaminasById(@Param("id") Long id);

    /**
     * Calcula el resumen estadistico de laminas para un album especifico.
     *
     * @param albumId identificador del album
     * @return proyeccion con los totales calculados en base de datos
     */
    @Query("""
            SELECT a.id AS albumId,
                   COUNT(l.id) AS totalLaminas,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 1 THEN 1L ELSE 0L END), 0L) AS tenidas,
                   COALESCE(SUM(CASE WHEN l.cantidad = 0 THEN 1L ELSE 0L END), 0L) AS faltantes,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 2 THEN 1L ELSE 0L END), 0L) AS conRepetidas,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 2 THEN CAST(l.cantidad - 1 AS long) ELSE 0L END), 0L) AS totalEjemplaresRepetidos
            FROM Album a LEFT JOIN a.laminas l
            WHERE a.id = :albumId
            GROUP BY a.id
            """)
    Optional<AlbumResumenProjection> obtenerResumenPorAlbumId(@Param("albumId") Long albumId);

    /**
     * Calcula el resumen estadistico para todos los albumes registrados (incluyendo albumes vacios).
     *
     * @return lista de proyecciones ordenadas por identificador de album
     */
    @Query("""
            SELECT a.id AS albumId,
                   COUNT(l.id) AS totalLaminas,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 1 THEN 1L ELSE 0L END), 0L) AS tenidas,
                   COALESCE(SUM(CASE WHEN l.cantidad = 0 THEN 1L ELSE 0L END), 0L) AS faltantes,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 2 THEN 1L ELSE 0L END), 0L) AS conRepetidas,
                   COALESCE(SUM(CASE WHEN l.cantidad >= 2 THEN CAST(l.cantidad - 1 AS long) ELSE 0L END), 0L) AS totalEjemplaresRepetidos
            FROM Album a LEFT JOIN a.laminas l
            GROUP BY a.id
            ORDER BY a.id ASC
            """)
    List<AlbumResumenProjection> obtenerResumenTodosLosAlbumes();
}
