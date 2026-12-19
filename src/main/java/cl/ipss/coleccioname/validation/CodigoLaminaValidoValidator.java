package cl.ipss.coleccioname.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Implementacion de la restriccion {@link CodigoLaminaValido}.
 */
public class CodigoLaminaValidoValidator implements ConstraintValidator<CodigoLaminaValido, String> {

    private static final Pattern PATRON_CODIGO = Pattern.compile("^[A-Za-z0-9_-]{1,30}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return PATRON_CODIGO.matcher(value.trim()).matches();
    }
}
