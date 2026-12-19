package cl.ipss.coleccioname.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que la URL de imagen sea {@code http(s)://...} o una ruta interna segura {@code /uploads/...}.
 */
@Documented
@Constraint(validatedBy = ImagenUrlValidaValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ImagenUrlValida {

    String message() default "La URL de imagen debe iniciar con http://, https:// o /uploads/ y no contener espacios ni '..'";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
