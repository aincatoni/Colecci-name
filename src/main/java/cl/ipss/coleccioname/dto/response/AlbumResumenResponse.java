package cl.ipss.coleccioname.dto.response;

import cl.ipss.coleccioname.repository.AlbumResumenProjection;
import lombok.Builder;
import lombok.Getter;

/**
 * Resumen estadistico de avance de un album.
 */
@Getter
@Builder
public class AlbumResumenResponse {

    private long totalLaminas;
    private long tenidas;
    private long faltantes;
    private long conRepetidas;
    private long totalEjemplaresRepetidos;
    private double porcentajeCompletado;

    /**
     * Retorna un resumen vacio con todos los contadores en cero.
     *
     * @return resumen inicial en cero
     */
    public static AlbumResumenResponse vacio() {
        return AlbumResumenResponse.builder()
                .totalLaminas(0L)
                .tenidas(0L)
                .faltantes(0L)
                .conRepetidas(0L)
                .totalEjemplaresRepetidos(0L)
                .porcentajeCompletado(0.0)
                .build();
    }

    /**
     * Construye el resumen calculando el porcentaje de completado a 1 decimal desde la proyeccion JPA.
     *
     * @param proj proyeccion de agregados del repositorio
     * @return resumen estadistico formateado
     */
    public static AlbumResumenResponse fromProjection(AlbumResumenProjection proj) {
        if (proj == null) {
            return vacio();
        }
        long total = proj.getTotalLaminas() != null ? proj.getTotalLaminas() : 0L;
        long tenidas = proj.getTenidas() != null ? proj.getTenidas() : 0L;
        long faltantes = proj.getFaltantes() != null ? proj.getFaltantes() : 0L;
        long conRepetidas = proj.getConRepetidas() != null ? proj.getConRepetidas() : 0L;
        long totalRep = proj.getTotalEjemplaresRepetidos() != null ? proj.getTotalEjemplaresRepetidos() : 0L;

        double porcentaje = total > 0 ? Math.round(((double) tenidas * 1000.0) / total) / 10.0 : 0.0;
        return AlbumResumenResponse.builder()
                .totalLaminas(total)
                .tenidas(tenidas)
                .faltantes(faltantes)
                .conRepetidas(conRepetidas)
                .totalEjemplaresRepetidos(totalRep)
                .porcentajeCompletado(porcentaje)
                .build();
    }
}
