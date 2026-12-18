package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.AuditoriaEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repositorio JPA para consultar y persistir eventos de auditoria en {@code auditoria_eventos}.
 */
public interface AuditoriaEventoRepository extends JpaRepository<AuditoriaEvento, Long> {

    /**
     * Lista todos los eventos de auditoria ordenados cronologicamente desde el mas reciente.
     *
     * @return eventos ordenados descendentemente
     */
    List<AuditoriaEvento> findAllByOrderByFechaHoraDescIdDesc();

    /**
     * Consulta eventos de auditoria aplicando filtros opcionales por entidad, accion y album.
     *
     * @param entidad nombre de entidad opcional ({@code "Album"} o {@code "Lamina"})
     * @param accion  accion de auditoria opcional
     * @param albumId identificador de album opcional
     * @return eventos coincidentes ordenados desde el mas reciente
     */
    @Query("""
            SELECT e FROM AuditoriaEvento e
            WHERE (:entidad IS NULL OR :entidad = '' OR LOWER(e.entidad) = LOWER(:entidad))
              AND (:accion IS NULL OR e.accion = :accion)
              AND (:albumId IS NULL OR e.albumId = :albumId)
            ORDER BY e.fechaHora DESC, e.id DESC
            """)
    List<AuditoriaEvento> buscarConFiltros(@Param("entidad") String entidad,
                                           @Param("accion") AccionAuditoria accion,
                                           @Param("albumId") Long albumId);
}
