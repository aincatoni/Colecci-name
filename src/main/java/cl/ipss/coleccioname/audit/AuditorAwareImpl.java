package cl.ipss.coleccioname.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

/**
 * Resuelve el identificador del coleccionista responsable para poblar {@code @CreatedBy} y {@code @LastModifiedBy}.
 * <p>
 * Lee el encabezado opcional {@code X-Usuario} cuando existe una solicitud HTTP activa y utiliza
 * {@code "coleccionista"} como valor por defecto.
 * </p>
 */
@Component("auditorAware")
public class AuditorAwareImpl implements AuditorAware<String> {

    private static final String HEADER_USUARIO = "X-Usuario";
    private static final String USUARIO_POR_DEFECTO = "coleccionista";
    private static final int MAX_LONGITUD = 80;

    @Override
    public Optional<String> getCurrentAuditor() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            String usuario = request.getHeader(HEADER_USUARIO);
            if (usuario != null && !usuario.isBlank()) {
                String limpio = usuario.trim();
                return Optional.of(limpio.length() > MAX_LONGITUD ? limpio.substring(0, MAX_LONGITUD) : limpio);
            }
        }
        return Optional.of(USUARIO_POR_DEFECTO);
    }
}
