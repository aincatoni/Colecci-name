package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Respuesta dedicada para el listado de laminas repetidas ({@code cantidad >= 2})
 * con conteo por lamina y total acumulado de ejemplares repetidos.
 */
@Getter
@Builder
public class RepetidasResponse {

    private Long albumId;
    private String albumNombre;
    private int totalLaminasRepetidas;
    private int totalEjemplaresRepetidos;
    private List<RepetidaItemResponse> laminas;

    /**
     * Detalle de cada lamina con ejemplares repetidos.
     */
    @Getter
    @Builder
    public static class RepetidaItemResponse {
        private Long id;
        private Long albumId;
        private String albumNombre;
        private String codigo;
        private Integer numeroOrden;
        private String nombre;
        private TipoLamina tipoLamina;
        private String seccion;
        private String imagenUrl;
        private Integer cantidadTotal;
        private Integer cantidadRepetidas;

        /**
         * Mapea una entidad {@link Lamina} repetida a su item de respuesta.
         *
         * @param lamina      entidad lamina
         * @param albumNombre nombre del album
         * @return item repetido
         */
        public static RepetidaItemResponse fromEntity(Lamina lamina, String albumNombre) {
            return RepetidaItemResponse.builder()
                    .id(lamina.getId())
                    .albumId(lamina.getAlbum() != null ? lamina.getAlbum().getId() : null)
                    .albumNombre(albumNombre)
                    .codigo(lamina.getCodigo())
                    .numeroOrden(lamina.getNumeroOrden())
                    .nombre(lamina.getNombre())
                    .tipoLamina(lamina.getTipoLamina())
                    .seccion(lamina.getSeccion())
                    .imagenUrl(lamina.getImagenUrl())
                    .cantidadTotal(lamina.getCantidad())
                    .cantidadRepetidas(lamina.getCantidadRepetidas())
                    .build();
        }
    }
}
