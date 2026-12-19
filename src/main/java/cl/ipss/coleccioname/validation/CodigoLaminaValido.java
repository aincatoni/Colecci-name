package cl.ipss.coleccioname.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que el codigo de lamina contenga solo letras, numeros, guion ({@code -}) y guion bajo ({@code _}),
 * con una longitud maxima de 30 caracteres.
 */
@Documented
@Constraint(validatedBy = CodigoLaminaValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface CodigoLaminaValido {

    String message() default "El codigo solo permite letras, numeros, guion y guion bajo (maximo 30 caracteres)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
