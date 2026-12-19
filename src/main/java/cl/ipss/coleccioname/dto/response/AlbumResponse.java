package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.Album;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representacion de salida de un {@link Album} con su resumen estadistico.
 */
@Getter
@Builder
public class AlbumResponse {

    private Long id;
    private String nombre;
    private String editorial;
    private String descripcion;
    private String imagenUrl;
    private LocalDate fechaLanzamiento;
    private String tipoLaminas;
    private Long version;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;
    private AlbumResumenResponse resumen;

    /**
     * Convierte una entidad {@link Album} y su resumen en DTO de respuesta.
     *
     * @param album   entidad persistida
     * @param resumen resumen estadistico asociado
     * @return respuesta DTO lista para serializar
     */
    public static AlbumResponse fromEntity(Album album, AlbumResumenResponse resumen) {
        return AlbumResponse.builder()
                .id(album.getId())
                .nombre(album.getNombre())
                .editorial(album.getEditorial())
                .descripcion(album.getDescripcion())
                .imagenUrl(album.getImagenUrl())
                .fechaLanzamiento(album.getFechaLanzamiento())
                .tipoLaminas(album.getTipoLaminas())
                .version(album.getVersion())
                .creadoEn(album.getCreadoEn())
                .actualizadoEn(album.getActualizadoEn())
                .resumen(resumen != null ? resumen : AlbumResumenResponse.vacio())
                .build();
    }
}
