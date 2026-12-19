package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Respuesta dedicada para el listado de laminas faltantes ({@code cantidad == 0}) por album o global.
 */
@Getter
@Builder
public class FaltantesResponse {

    private Long albumId;
    private String albumNombre;
    private int totalFaltantes;
    private List<FaltanteItemResponse> laminas;

    /**
     * Detalle de cada lamina faltante.
     */
    @Getter
    @Builder
    public static class FaltanteItemResponse {
        private Long id;
        private Long albumId;
        private String albumNombre;
        private String codigo;
        private Integer numeroOrden;
        private String nombre;
        private TipoLamina tipoLamina;
        private String seccion;
        private String imagenUrl;
        private Integer cantidad;
        private EstadoLamina estado;

        /**
         * Mapea una entidad {@link Lamina} faltante a su item de respuesta.
         *
         * @param lamina      entidad lamina
         * @param albumNombre nombre del album
         * @return item faltante
         */
        public static FaltanteItemResponse fromEntity(Lamina lamina, String albumNombre) {
            return FaltanteItemResponse.builder()
                    .id(lamina.getId())
                    .albumId(lamina.getAlbum() != null ? lamina.getAlbum().getId() : null)
                    .albumNombre(albumNombre)
                    .codigo(lamina.getCodigo())
                    .numeroOrden(lamina.getNumeroOrden())
                    .nombre(lamina.getNombre())
                    .tipoLamina(lamina.getTipoLamina())
                    .seccion(lamina.getSeccion())
                    .imagenUrl(lamina.getImagenUrl())
                    .cantidad(lamina.getCantidad())
                    .estado(lamina.getEstado())
                    .build();
        }
    }
}
