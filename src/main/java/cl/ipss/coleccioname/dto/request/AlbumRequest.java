package cl.ipss.coleccioname.dto.request;

import cl.ipss.coleccioname.validation.FechaLanzamientoValida;
import cl.ipss.coleccioname.validation.ImagenUrlValida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Payload de entrada para crear o actualizar un {@code Album}.
 */
@Getter
@Setter
public class AlbumRequest {

    @NotBlank(message = "El nombre del album es obligatorio")
    @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
    private String nombre;

    @Size(max = 80, message = "La editorial no puede superar los 80 caracteres")
    private String editorial;

    @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres")
    private String descripcion;

    @ImagenUrlValida
    @Size(max = 500, message = "La URL de portada no puede superar los 500 caracteres")
    private String imagenUrl;

    @NotNull(message = "La fecha de lanzamiento es obligatoria")
    @FechaLanzamientoValida
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaLanzamiento;

    @NotBlank(message = "La descripcion de tipos de laminas es obligatoria")
    @Size(min = 3, max = 100, message = "El campo tipoLaminas debe tener entre 3 y 100 caracteres")
    private String tipoLaminas;
}
