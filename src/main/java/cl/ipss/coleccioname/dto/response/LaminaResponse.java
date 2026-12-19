package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representacion de salida de una {@link Lamina} con estado y repetidas derivados.
 */
@Getter
@Builder
public class LaminaResponse {

    private Long id;
    private Long albumId;
    private String albumNombre;
    private String codigo;
    private Integer numeroOrden;
    private String nombre;
    private TipoLamina tipoLamina;
    private String seccion;
    private LocalDate fechaLanzamiento;
    private String imagenUrl;
    private Integer cantidad;
    private EstadoLamina estado;
    private Integer cantidadRepetidas;
    private Long version;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;

    /**
     * Convierte una entidad {@link Lamina} indicando explicitamente el nombre del album
     * (evita acceder a proxies lazy si no es necesario).
     *
     * @param lamina      entidad lamina
     * @param albumNombre nombre del album contenedor
     * @return DTO de respuesta
     */
    public static LaminaResponse fromEntity(Lamina lamina, String albumNombre) {
        return LaminaResponse.builder()
                .id(lamina.getId())
                .albumId(lamina.getAlbum() != null ? lamina.getAlbum().getId() : null)
                .albumNombre(albumNombre)
                .codigo(lamina.getCodigo())
                .numeroOrden(lamina.getNumeroOrden())
                .nombre(lamina.getNombre())
                .tipoLamina(lamina.getTipoLamina())
                .seccion(lamina.getSeccion())
                .fechaLanzamiento(lamina.getFechaLanzamiento())
                .imagenUrl(lamina.getImagenUrl())
                .cantidad(lamina.getCantidad())
                .estado(lamina.getEstado())
                .cantidadRepetidas(lamina.getCantidadRepetidas())
                .version(lamina.getVersion())
                .creadoEn(lamina.getCreadoEn())
                .actualizadoEn(lamina.getActualizadoEn())
                .build();
    }

    /**
     * Convierte una entidad {@link Lamina} cuando su relacion {@code album} ya esta inicializada.
     *
     * @param lamina entidad lamina
     * @return DTO de respuesta
     */
    public static LaminaResponse fromEntity(Lamina lamina) {
        String nombreAlbum = lamina.getAlbum() != null ? lamina.getAlbum().getNombre() : null;
        return fromEntity(lamina, nombreAlbum);
    }
}
