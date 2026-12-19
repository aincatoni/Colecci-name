package cl.ipss.coleccioname.audit;

import cl.ipss.coleccioname.model.AccionAuditoria;

/**
 * Puerto de auditoria en tiempo real que desacopla los servicios de negocio
 * del motor de persistencia de eventos (MySQL o NoSQL).
 */
public interface AuditoriaEventoPort {

    /**
     * Registra un evento auditable dentro de la transaccion activa.
     *
     * @param accion          accion ejecutada
     * @param entidad         nombre de la entidad afectada ({@code "Album"} o {@code "Lamina"})
     * @param entidadId       identificador de la entidad ({@code null} en cargas masivas)
     * @param albumId         identificador del album relacionado
     * @param origen          canal de origen ({@code "API"}, {@code "WEB"} o {@code "SISTEMA"})
     * @param detalleAnterior estado previo resumido (si aplica)
     * @param detalleNuevo    estado posterior resumido o descripcion de la operacion
     */
    void registrar(AccionAuditoria accion,
                   String entidad,
                   Long entidadId,
                   Long albumId,
                   String origen,
                   String detalleAnterior,
                   String detalleNuevo);
}
