package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.AuditoriaEvento;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Representacion de salida de un evento de la bitacora de auditoria.
 */
@Getter
@Builder
public class AuditoriaResponse {

    private Long id;
    private AccionAuditoria accion;
    private String entidad;
    private Long entidadId;
    private Long albumId;
    private String usuarioResponsable;
    private String origen;
    private LocalDateTime fechaHora;
    private String detalleAnterior;
    private String detalleNuevo;

    /**
     * Convierte una entidad {@link AuditoriaEvento} en DTO de respuesta.
     *
     * @param evento entidad de auditoria
     * @return DTO de respuesta
     */
    public static AuditoriaResponse fromEntity(AuditoriaEvento evento) {
        return AuditoriaResponse.builder()
                .id(evento.getId())
                .accion(evento.getAccion())
                .entidad(evento.getEntidad())
                .entidadId(evento.getEntidadId())
                .albumId(evento.getAlbumId())
                .usuarioResponsable(evento.getUsuarioResponsable())
                .origen(evento.getOrigen())
                .fechaHora(evento.getFechaHora())
                .detalleAnterior(evento.getDetalleAnterior())
                .detalleNuevo(evento.getDetalleNuevo())
                .build();
    }
}
