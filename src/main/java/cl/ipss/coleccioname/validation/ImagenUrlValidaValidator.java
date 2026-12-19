package cl.ipss.coleccioname.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Implementacion de la restriccion {@link ImagenUrlValida}.
 */
public class ImagenUrlValidaValidator implements ConstraintValidator<ImagenUrlValida, String> {

    private static final int MAX_LONGITUD = 500;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        String url = value.trim();
        if (url.length() > MAX_LONGITUD || url.contains("..") || url.chars().anyMatch(Character::isWhitespace)) {
            return false;
        }
        return url.startsWith("http://") || url.startsWith("https://") || url.startsWith("/uploads/");
    }
}
