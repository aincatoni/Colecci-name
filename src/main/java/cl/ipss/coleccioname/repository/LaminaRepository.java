package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la gestion de {@link Lamina} y sus consultas derivadas y filtradas.
 */
public interface LaminaRepository extends JpaRepository<Lamina, Long> {

    /**
     * Lista todas las laminas de un album ordenadas por identificador ascendente.
     *
     * @param albumId identificador del album
     * @return laminas del album
     */
    List<Lamina> findByAlbumIdOrderByIdAsc(Long albumId);

    /**
     * Busca una lamina verificando que pertenezca al album indicado.
     *
     * @param id      identificador de la lamina
     * @param albumId identificador del album
     * @return lamina encontrada, si existe y pertenece al album
     */
    Optional<Lamina> findByIdAndAlbumId(Long id, Long albumId);

    /**
     * Busca una lamina dentro de un album por su codigo (insensible a mayusculas).
     *
     * @param albumId identificador del album
     * @param codigo  codigo de la lamina
     * @return lamina encontrada, si existe
     */
    Optional<Lamina> findByAlbumIdAndCodigoIgnoreCase(Long albumId, String codigo);

    /**
     * Verifica si existe una lamina con el codigo dado dentro de un album.
     *
     * @param albumId identificador del album
     * @param codigo  codigo de la lamina
     * @return {@code true} si existe
     */
    boolean existsByAlbumIdAndCodigoIgnoreCase(Long albumId, String codigo);

    /**
     * Verifica si existe otra lamina distinta a {@code id} con el mismo codigo en el album.
     *
     * @param albumId identificador del album
     * @param codigo  codigo a validar
     * @param id      identificador excluido
     * @return {@code true} si existe conflicto
     */
    boolean existsByAlbumIdAndCodigoIgnoreCaseAndIdNot(Long albumId, String codigo, Long id);

    /**
     * Cuenta cuantas laminas pertenecen a un album.
     *
     * @param albumId identificador del album
     * @return cantidad de laminas asociadas
     */
    long countByAlbumId(Long albumId);

    /**
     * Consulta derivada por cantidad exacta dentro de un album (usada con {@code 0} para faltantes).
     *
     * @param albumId  identificador del album
     * @param cantidad cantidad exacta buscada
     * @return listado de laminas coincidentes
     */
    List<Lamina> findByAlbumIdAndCantidadOrderByIdAsc(Long albumId, Integer cantidad);

    /**
     * Consulta derivada para laminas con cantidad superior a un umbral dentro de un album
     * (usada con {@code 1} para listar repetidas).
     *
     * @param albumId  identificador del album
     * @param cantidad umbral exclusivo inferior
     * @return listado de laminas coincidentes
     */
    List<Lamina> findByAlbumIdAndCantidadGreaterThanOrderByIdAsc(Long albumId, Integer cantidad);

    /**
     * Elimina todas las laminas asociadas a un album (usado en borrado forzado de album).
     *
     * @param albumId identificador del album
     */
    void deleteByAlbumId(Long albumId);

    /**
     * Lista globalmente las laminas con una cantidad exacta (por ejemplo {@code 0} para faltantes),
     * cargando su album asociado para evitar consultas N+1.
     *
     * @param cantidad cantidad exacta buscada
     * @return laminas globales ordenadas por album e ID
     */
    @EntityGraph(attributePaths = "album")
    List<Lamina> findByCantidadOrderByAlbumIdAscIdAsc(Integer cantidad);

    /**
     * Lista globalmente las laminas con cantidad superior a un umbral (por ejemplo {@code 1} para repetidas),
     * cargando su album asociado para evitar consultas N+1.
     *
     * @param cantidad umbral exclusivo inferior
     * @return laminas globales ordenadas por album e ID
     */
    @EntityGraph(attributePaths = "album")
    List<Lamina> findByCantidadGreaterThanOrderByAlbumIdAscIdAsc(Integer cantidad);

    /**
     * Busca laminas de un album aplicando filtros opcionales combinados por estado derivado,
     * tipo de lamina, seccion y texto libre en codigo, nombre o seccion.
     *
     * @param albumId    identificador del album
     * @param estado     estado derivado opcional
     * @param tipoLamina tipo de lamina opcional
     * @param seccion    fragmento de seccion opcional
     * @param q          texto de busqueda en codigo, nombre o seccion
     * @return laminas filtradas ordenadas por numero de orden y luego ID
     */
    default List<Lamina> buscarConFiltros(Long albumId,
                                        EstadoLamina estado,
                                        TipoLamina tipoLamina,
                                        String seccion,
                                        String q) {
        Integer minCantidad = null;
        Integer maxCantidad = null;
        if (estado == EstadoLamina.FALTANTE) {
            minCantidad = 0;
            maxCantidad = 0;
        } else if (estado == EstadoLamina.TENIDA) {
            minCantidad = 1;
            maxCantidad = 1;
        } else if (estado == EstadoLamina.REPETIDA) {
            minCantidad = 2;
        }
        return buscarConFiltrosPorRangoCantidad(albumId, minCantidad, maxCantidad, tipoLamina, seccion, q);
    }

    /**
     * Consulta JPQL interna que filtra por rango de {@code cantidad} (derivado de {@link EstadoLamina}),
     * tipo de lamina, seccion y texto libre en codigo, nombre o seccion.
     *
     * @param albumId     identificador del album
     * @param minCantidad cantidad minima inclusive opcional
     * @param maxCantidad cantidad maxima inclusive opcional
     * @param tipoLamina  tipo de lamina opcional
     * @param seccion     fragmento de seccion opcional
     * @param q           texto de busqueda en codigo, nombre o seccion
     * @return laminas filtradas ordenadas por numero de orden y luego ID
     */
    @Query("""
            SELECT l FROM Lamina l
            WHERE l.album.id = :albumId
              AND (:minCantidad IS NULL OR l.cantidad >= :minCantidad)
              AND (:maxCantidad IS NULL OR l.cantidad <= :maxCantidad)
              AND (:tipoLamina IS NULL OR l.tipoLamina = :tipoLamina)
              AND (:seccion IS NULL OR :seccion = '' OR LOWER(COALESCE(l.seccion, '')) LIKE LOWER(CONCAT('%', :seccion, '%')))
              AND (:q IS NULL OR :q = '' OR LOWER(l.codigo) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(l.nombre) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(COALESCE(l.seccion, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY CASE WHEN l.numeroOrden IS NULL THEN 1 ELSE 0 END ASC, l.numeroOrden ASC, l.id ASC
            """)
    List<Lamina> buscarConFiltrosPorRangoCantidad(@Param("albumId") Long albumId,
                                                  @Param("minCantidad") Integer minCantidad,
                                                  @Param("maxCantidad") Integer maxCantidad,
                                                  @Param("tipoLamina") TipoLamina tipoLamina,
                                                  @Param("seccion") String seccion,
                                                  @Param("q") String q);

    /**
     * Lista las secciones distintas no vacias presentes en un album.
     *
     * @param albumId identificador del album
     * @return secciones distintas ordenadas alfabeticamente
     */
    @Query("""
            SELECT DISTINCT l.seccion FROM Lamina l
            WHERE l.album.id = :albumId
              AND l.seccion IS NOT NULL
              AND TRIM(l.seccion) <> ''
            ORDER BY l.seccion ASC
            """)
    List<String> findSeccionesDistintasPorAlbum(@Param("albumId") Long albumId);
}
