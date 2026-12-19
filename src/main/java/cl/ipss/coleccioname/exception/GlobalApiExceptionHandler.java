package cl.ipss.coleccioname.exception;

import cl.ipss.coleccioname.dto.response.ApiErrorResponse;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manejador global de excepciones para todos los controladores REST bajo {@code /api/**}.
 * Devuelve respuestas uniformes {@link ApiErrorResponse} en espanol sin exponer trazas internas.
 */
@RestControllerAdvice(basePackages = "cl.ipss.coleccioname.controller.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalApiExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleNoEncontrado(
            RecursoNoEncontradoException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ConflictoNegocioException.class)
    public ResponseEntity<ApiErrorResponse> handleConflicto(
            ConflictoNegocioException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ApiErrorResponse> handleConcurrencia(
            Exception ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.CONFLICT,
                "El registro fue modificado concurrentemente. Recargue los datos e intente nuevamente.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleIntegridadDatos(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.CONFLICT,
                "La operacion infringe una restriccion de unicidad o integridad en la base de datos.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ApiErrorResponse> handleReglaNegocio(
            ReglaNegocioException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        if (ex.getCampo() != null && !ex.getCampo().isBlank()) {
            campos.put(ex.getCampo(), ex.getMessage());
        }
        return construirRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), request, campos);
    }

    @ExceptionHandler(ArchivoInvalidoException.class)
    public ResponseEntity<ApiErrorResponse> handleArchivoInvalido(
            ArchivoInvalidoException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request,
                Map.of("archivo", ex.getMessage())
        );
    }

    @ExceptionHandler(TipoArchivoNoSoportadoException.class)
    public ResponseEntity<ApiErrorResponse> handleTipoArchivoNoSoportado(
            TipoArchivoNoSoportadoException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                ex.getMessage(),
                request,
                Map.of("archivo", ex.getMessage())
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleTamanoExcedido(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {
        String mensaje = "El archivo supera el tamano maximo permitido de 5 MB";
        return construirRespuesta(
                HttpStatus.PAYLOAD_TOO_LARGE,
                mensaje,
                request,
                Map.of("archivo", mensaje)
        );
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiErrorResponse> handleParteFaltante(
            MissingServletRequestPartException ex, HttpServletRequest request) {
        String campo = ex.getRequestPartName();
        String mensaje = "Debe adjuntar la parte requerida '" + campo + "'";
        return construirRespuesta(HttpStatus.BAD_REQUEST, mensaje, request, Map.of(campo, mensaje));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleParametroFaltante(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        String campo = ex.getParameterName();
        String mensaje = "El parametro '" + campo + "' es obligatorio";
        return construirRespuesta(HttpStatus.BAD_REQUEST, mensaje, request, Map.of(campo, mensaje));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidacionCampos(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validacion en los datos enviados",
                request,
                campos
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> {
            String ruta = v.getPropertyPath().toString();
            String campo = ruta.contains(".") ? ruta.substring(ruta.lastIndexOf('.') + 1) : ruta;
            campos.putIfAbsent(campo, v.getMessage());
        });
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validacion en los datos enviados",
                request,
                campos
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleJsonInvalido(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        Throwable causa = ex.getCause();
        if (causa instanceof InvalidFormatException ife) {
            String campo = construirRutaCampo(ife);
            String detalle = mensajeFormatoInvalido(campo, ife.getTargetType());
            campos.put(campo, detalle);
        } else {
            campos.put("body", "El cuerpo JSON de la solicitud es invalido o esta vacio");
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Formato o tipo de dato invalido en la solicitud",
                request,
                campos
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTipoParametroInvalido(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String campo = ex.getName() != null ? ex.getName() : "parametro";
        String detalle = mensajeFormatoInvalido(campo, ex.getRequiredType());
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Parametro con tipo de dato invalido en la solicitud",
                request,
                Map.of(campo, detalle)
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMetodoNoSoportado(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Metodo HTTP no soportado para esta ruta: " + ex.getMethod(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMediaTypeNoSoportado(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Tipo de contenido no soportado en la solicitud",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleRutaNoEncontrada(
            NoResourceFoundException ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Recurso o ruta no encontrada",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleErrorGeneral(
            Exception ex, HttpServletRequest request) {
        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrio un error interno al procesar la solicitud",
                request,
                Map.of()
        );
    }

    private ResponseEntity<ApiErrorResponse> construirRespuesta(HttpStatus status,
                                                                String mensaje,
                                                                HttpServletRequest request,
                                                                Map<String, String> erroresPorCampo) {
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(mensaje)
                .path(request.getRequestURI())
                .erroresPorCampo(erroresPorCampo != null ? erroresPorCampo : Map.of())
                .build();
        return ResponseEntity.status(status).body(body);
    }

    private String construirRutaCampo(InvalidFormatException ife) {
        if (ife.getPath() == null || ife.getPath().isEmpty()) {
            return "body";
        }
        StringBuilder sb = new StringBuilder();
        for (JsonMappingException.Reference ref : ife.getPath()) {
            if (ref.getFieldName() != null) {
                if (!sb.isEmpty()) {
                    sb.append('.');
                }
                sb.append(ref.getFieldName());
            } else if (ref.getIndex() >= 0) {
                sb.append('[').append(ref.getIndex()).append(']');
            }
        }
        return sb.isEmpty() ? "body" : sb.toString();
    }

    private String mensajeFormatoInvalido(String campo, Class<?> targetType) {
        if (targetType == null) {
            return "El campo '" + campo + "' tiene un formato o tipo de dato invalido";
        }
        if (targetType == Integer.class || targetType == int.class
                || targetType == Long.class || targetType == long.class) {
            return "El campo '" + campo + "' debe ser un número entero válido";
        }
        if (targetType == LocalDate.class) {
            return "El campo '" + campo + "' debe tener formato de fecha YYYY-MM-DD";
        }
        if (targetType.isEnum()) {
            String valores = Arrays.stream(targetType.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            return "El campo '" + campo + "' debe ser uno de los valores permitidos: " + valores;
        }
        return "El campo '" + campo + "' tiene un tipo de dato invalido";
    }
}
