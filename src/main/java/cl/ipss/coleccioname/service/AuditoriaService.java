package cl.ipss.coleccioname.service;

import cl.ipss.coleccioname.dto.response.AuditoriaResponse;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.AuditoriaEvento;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de consulta en tiempo real de la bitacora de auditoria.
 */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaEventoRepository auditoriaRepository;

    /**
     * Lista eventos de auditoria ordenados desde el mas reciente, con filtros opcionales.
     *
     * @param entidad nombre de entidad opcional ({@code "Album"} o {@code "Lamina"})
     * @param accion  accion opcional
     * @param albumId identificador de album opcional
     * @return lista de eventos encontrados
     */
    @Transactional(readOnly = true)
    public List<AuditoriaResponse> listar(String entidad, AccionAuditoria accion, Long albumId) {
        String entidadNormalizada = entidad != null && !entidad.isBlank() ? entidad.trim() : null;
        List<AuditoriaEvento> eventos = (entidadNormalizada == null && accion == null && albumId == null)
                ? auditoriaRepository.findAllByOrderByFechaHoraDescIdDesc()
                : auditoriaRepository.buscarConFiltros(entidadNormalizada, accion, albumId);

        return eventos.stream()
                .map(AuditoriaResponse::fromEntity)
                .toList();
    }
}
