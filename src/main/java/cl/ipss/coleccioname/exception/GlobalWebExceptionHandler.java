package cl.ipss.coleccioname.exception;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Manejador global de excepciones para los controladores Web MVC bajo {@code cl.ipss.coleccioname.controller.web}.
 * Renderiza vistas HTML amigables en espanol sin exponer trazas internas ni interferir con {@code /api/**}.
 */
@ControllerAdvice(basePackages = "cl.ipss.coleccioname.controller.web")
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalWebExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ModelAndView handleNoEncontrado(RecursoNoEncontradoException ex, HttpServletRequest request) {
        return construirVistaError("error/404", HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler({
            ReglaNegocioException.class,
            ArchivoInvalidoException.class,
            MissingServletRequestParameterException.class
    })
    public ModelAndView handleBadRequest(Exception ex, HttpServletRequest request) {
        return construirVistaError("error/400", HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleTipoParametroInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String nombre = ex.getName() != null ? ex.getName() : "parámetro";
        String mensaje = "El valor ingresado para '" + nombre + "' no tiene un formato válido.";
        return construirVistaError("error/400", HttpStatus.BAD_REQUEST, mensaje, request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleTamanoExcedido(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return construirVistaError(
                "error/400",
                HttpStatus.PAYLOAD_TOO_LARGE,
                "El archivo adjunto supera el tamaño máximo permitido de 5 MB.",
                request
        );
    }

    @ExceptionHandler(TipoArchivoNoSoportadoException.class)
    public ModelAndView handleTipoArchivoNoSoportado(TipoArchivoNoSoportadoException ex, HttpServletRequest request) {
        return construirVistaError("error/400", HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), request);
    }

    @ExceptionHandler({
            ConflictoNegocioException.class,
            DataIntegrityViolationException.class,
            ObjectOptimisticLockingFailureException.class,
            OptimisticLockException.class
    })
    public ModelAndView handleConflicto(Exception ex, HttpServletRequest request) {
        String mensaje = (ex instanceof ConflictoNegocioException)
                ? ex.getMessage()
                : "La operación generó un conflicto de integridad o concurrencia. Recargue e intente nuevamente.";
        return construirVistaError("error/409", HttpStatus.CONFLICT, mensaje, request);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleErrorGeneral(Exception ex, HttpServletRequest request) {
        return construirVistaError(
                "error/500",
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado al procesar su solicitud.",
                request
        );
    }

    private ModelAndView construirVistaError(String vista,
                                             HttpStatus status,
                                             String mensaje,
                                             HttpServletRequest request) {
        ModelAndView mav = new ModelAndView(vista);
        mav.setStatus(status);
        mav.addObject("codigoEstado", status.value());
        mav.addObject("tituloEstado", status.getReasonPhrase());
        mav.addObject("mensaje", mensaje);
        mav.addObject("ruta", request.getRequestURI());
        return mav;
    }
}
