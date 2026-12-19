package cl.ipss.coleccioname.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

/**
 * Implementacion de la restriccion {@link FechaLanzamientoValida}.
 */
public class FechaLanzamientoValidaValidator implements ConstraintValidator<FechaLanzamientoValida, LocalDate> {

    private static final LocalDate FECHA_MINIMA = LocalDate.of(1900, 1, 1);

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        LocalDate fechaMaxima = LocalDate.now().plusYears(2);
        return !value.isBefore(FECHA_MINIMA) && !value.isAfter(fechaMaxima);
    }
}
