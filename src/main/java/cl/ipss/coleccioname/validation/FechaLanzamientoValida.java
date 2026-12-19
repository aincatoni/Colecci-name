package cl.ipss.coleccioname.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que una fecha de lanzamiento se encuentre entre {@code 1900-01-01} y dos anos en el futuro.
 */
@Documented
@Constraint(validatedBy = FechaLanzamientoValidaValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface FechaLanzamientoValida {

    String message() default "La fecha de lanzamiento debe estar entre 1900-01-01 y dentro de los proximos 2 anos";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
