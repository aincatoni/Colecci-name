package cl.ipss.coleccioname.audit;

import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.AuditoriaEvento;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Adaptador JPA que persiste los eventos de auditoria en {@code auditoria_eventos}
 * participando en la misma transaccion del caso de uso.
 */
@Component
@RequiredArgsConstructor
public class JpaAuditoriaEventoAdapter implements AuditoriaEventoPort {

    private final AuditoriaEventoRepository auditoriaRepository;
    private final AuditorAware<String> auditorAware;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void registrar(AccionAuditoria accion,
                          String entidad,
                          Long entidadId,
                          Long albumId,
                          String origen,
                          String detalleAnterior,
                          String detalleNuevo) {
        AuditoriaEvento evento = new AuditoriaEvento();
        evento.setAccion(accion);
        evento.setEntidad(entidad);
        evento.setEntidadId(entidadId);
        evento.setAlbumId(albumId);
        evento.setUsuarioResponsable(auditorAware.getCurrentAuditor().orElse("coleccionista"));
        evento.setOrigen(origen != null && !origen.isBlank() ? origen : "SISTEMA");
        evento.setFechaHora(LocalDateTime.now());
        evento.setDetalleAnterior(detalleAnterior);
        evento.setDetalleNuevo(detalleNuevo);
        auditoriaRepository.save(evento);
    }
}
