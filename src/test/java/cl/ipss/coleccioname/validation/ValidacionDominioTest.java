package cl.ipss.coleccioname.validation;

import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.model.TipoLamina;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas unitarias de Bean Validation y validadores personalizados del dominio.
 */
class ValidacionDominioTest {

    private static Validator validator;

    @BeforeAll
    static void inicializar() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void debeAceptarCodigoLaminaValidoYRechazarFormatosInvalidos() {
        LaminaRequest valida = crearLaminaValida();
        valida.setCodigo("ARG-10_A");
        assertThat(validator.validate(valida)).isEmpty();

        LaminaRequest conEspacios = crearLaminaValida();
        conEspacios.setCodigo("ARG 10");
        Set<ConstraintViolation<LaminaRequest>> erroresEspacio = validator.validate(conEspacios);
        assertThat(erroresEspacio).anyMatch(v -> v.getPropertyPath().toString().equals("codigo"));

        LaminaRequest conSimbolo = crearLaminaValida();
        conSimbolo.setCodigo("ARG@10");
        Set<ConstraintViolation<LaminaRequest>> erroresSimbolo = validator.validate(conSimbolo);
        assertThat(erroresSimbolo).anyMatch(v -> v.getPropertyPath().toString().equals("codigo"));

        LaminaRequest muyLargo = crearLaminaValida();
        muyLargo.setCodigo("A".repeat(31));
        Set<ConstraintViolation<LaminaRequest>> erroresLargo = validator.validate(muyLargo);
        assertThat(erroresLargo).anyMatch(v -> v.getPropertyPath().toString().equals("codigo"));
    }

    @Test
    void debeValidarImagenUrlAceptandoHttpHttpsYUploadsLocales() {
        AlbumRequest album = crearAlbumValido();
        album.setImagenUrl(null);
        assertThat(validator.validate(album)).isEmpty();

        album.setImagenUrl("");
        assertThat(validator.validate(album)).isEmpty();

        album.setImagenUrl("https://ejemplo.cl/portada.png");
        assertThat(validator.validate(album)).isEmpty();

        album.setImagenUrl("http://ejemplo.cl/portada.jpg");
        assertThat(validator.validate(album)).isEmpty();

        album.setImagenUrl("/uploads/albumes/abc-123.webp");
        assertThat(validator.validate(album)).isEmpty();

        album.setImagenUrl("ftp://ejemplo.cl/portada.png");
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("imagenUrl"));

        album.setImagenUrl("/uploads/../secreto.txt");
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("imagenUrl"));

        album.setImagenUrl("ruta-relativa.png");
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("imagenUrl"));

        album.setImagenUrl("https://ejemplo.cl/con espacio.png");
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("imagenUrl"));
    }

    @Test
    void debeValidarRangoDeFechaLanzamiento() {
        AlbumRequest album = crearAlbumValido();
        album.setFechaLanzamiento(LocalDate.of(1900, 1, 1));
        assertThat(validator.validate(album)).isEmpty();

        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        assertThat(validator.validate(album)).isEmpty();

        album.setFechaLanzamiento(LocalDate.of(1899, 12, 31));
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("fechaLanzamiento"));

        album.setFechaLanzamiento(LocalDate.now().plusYears(3));
        assertThat(validator.validate(album)).anyMatch(v -> v.getPropertyPath().toString().equals("fechaLanzamiento"));
    }

    private AlbumRequest crearAlbumValido() {
        AlbumRequest req = new AlbumRequest();
        req.setNombre("Mundial 2026");
        req.setEditorial("Panini");
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        req.setTipoLaminas("Comunes y Especiales");
        return req;
    }

    private LaminaRequest crearLaminaValida() {
        LaminaRequest req = new LaminaRequest();
        req.setCodigo("ARG-10");
        req.setNombre("Lionel Messi");
        req.setTipoLamina(TipoLamina.DORADA);
        req.setCantidad(1);
        return req;
    }
}
