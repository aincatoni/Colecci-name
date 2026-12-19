package cl.ipss.coleccioname.service;

import cl.ipss.coleccioname.audit.AuditoriaEventoPort;
import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.dto.response.AlbumResumenResponse;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.exception.RecursoNoEncontradoException;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AlbumResumenProjection;
import cl.ipss.coleccioname.repository.LaminaRepository;
import cl.ipss.coleccioname.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Servicio de negocio para la gestion integral de albumes y sus resumenes de avance.
 */
@Service
@RequiredArgsConstructor
public class AlbumService {

    private final AlbumRepository albumRepository;
    private final LaminaRepository laminaRepository;
    private final StorageService storageService;
    private final AuditoriaEventoPort auditoriaPort;

    /**
     * Lista todos los albumes (con filtro opcional por nombre) junto con sus estadisticas.
     *
     * @param nombre filtro parcial opcional sobre el nombre del album
     * @return lista de albumes con su resumen
     */
    @Transactional(readOnly = true)
    public List<AlbumResponse> listar(String nombre) {
        List<Album> albumes = (nombre != null && !nombre.isBlank())
                ? albumRepository.findByNombreContainingIgnoreCaseOrderByIdAsc(nombre.trim())
                : albumRepository.findAllByOrderByIdAsc();

        Map<Long, AlbumResumenProjection> resumenPorId = albumRepository.obtenerResumenTodosLosAlbumes()
                .stream()
                .collect(Collectors.toMap(AlbumResumenProjection::getAlbumId, Function.identity()));

        return albumes.stream()
                .map(album -> AlbumResponse.fromEntity(
                        album,
                        AlbumResumenResponse.fromProjection(resumenPorId.get(album.getId()))
                ))
                .toList();
    }

    /**
     * Obtiene el detalle de un album por su identificador.
     *
     * @param albumId identificador del album
     * @return detalle y resumen estadistico del album
     */
    @Transactional(readOnly = true)
    public AlbumResponse obtenerPorId(Long albumId) {
        Album album = buscarAlbumObligatorio(albumId);
        AlbumResumenResponse resumen = albumRepository.obtenerResumenPorAlbumId(albumId)
                .map(AlbumResumenResponse::fromProjection)
                .orElseGet(AlbumResumenResponse::vacio);
        return AlbumResponse.fromEntity(album, resumen);
    }

    /**
     * Crea un nuevo album validando unicidad de nombre y registrando auditoria transaccional.
     *
     * @param request datos del album
     * @param origen  canal de origen ({@code "API"}, {@code "WEB"}, {@code "SISTEMA"})
     * @return album creado
     */
    @Transactional(rollbackFor = Exception.class)
    public AlbumResponse crear(AlbumRequest request, String origen) {
        String nombreLimpio = request.getNombre().trim();
        if (albumRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new ConflictoNegocioException("Ya existe un album con el nombre '" + nombreLimpio + "'");
        }

        Album album = new Album();
        aplicarDatos(album, request, nombreLimpio);

        Album guardado = albumRepository.save(album);
        auditoriaPort.registrar(
                AccionAuditoria.CREAR,
                "Album",
                guardado.getId(),
                guardado.getId(),
                origen,
                null,
                resumenTextoAlbum(guardado)
        );
        return AlbumResponse.fromEntity(guardado, AlbumResumenResponse.vacio());
    }

    /**
     * Actualiza los datos de un album existente validando unicidad de nombre y auditando cambios.
     *
     * @param albumId identificador del album
     * @param request datos actualizados
     * @param origen  canal de origen
     * @return album actualizado con su resumen
     */
    @Transactional(rollbackFor = Exception.class)
    public AlbumResponse actualizar(Long albumId, AlbumRequest request, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        String nombreLimpio = request.getNombre().trim();

        if (albumRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, albumId)) {
            throw new ConflictoNegocioException("Ya existe otro album con el nombre '" + nombreLimpio + "'");
        }

        String anterior = resumenTextoAlbum(album);
        aplicarDatos(album, request, nombreLimpio);
        Album actualizado = albumRepository.save(album);

        auditoriaPort.registrar(
                AccionAuditoria.ACTUALIZAR,
                "Album",
                actualizado.getId(),
                actualizado.getId(),
                origen,
                anterior,
                resumenTextoAlbum(actualizado)
        );

        AlbumResumenResponse resumen = albumRepository.obtenerResumenPorAlbumId(albumId)
                .map(AlbumResumenResponse::fromProjection)
                .orElseGet(AlbumResumenResponse::vacio);
        return AlbumResponse.fromEntity(actualizado, resumen);
    }

    /**
     * Elimina un album. Si posee laminas asociadas y {@code forzar} es {@code false},
     * lanza {@link ConflictoNegocioException} (HTTP 409) para proteger la integridad referencial.
     *
     * @param albumId identificador del album
     * @param forzar  {@code true} para confirmar borrado en cascada de sus laminas
     * @param origen  canal de origen
     */
    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long albumId, boolean forzar, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        long cantidadLaminas = laminaRepository.countByAlbumId(albumId);

        if (cantidadLaminas > 0 && !forzar) {
            throw new ConflictoNegocioException(
                    "No se puede eliminar el album porque tiene " + cantidadLaminas
                            + " laminas asociadas. Use ?forzar=true para confirmar el borrado completo.");
        }

        String anterior = resumenTextoAlbum(album) + " (laminas=" + cantidadLaminas + ")";
        String portadaAnterior = album.getImagenUrl();

        if (cantidadLaminas > 0) {
            List<Lamina> laminas = laminaRepository.findByAlbumIdOrderByIdAsc(albumId);
            laminas.forEach(lamina -> storageService.eliminarSiEsLocal(lamina.getImagenUrl()));
            laminaRepository.deleteByAlbumId(albumId);
        }

        albumRepository.delete(album);
        storageService.eliminarSiEsLocal(portadaAnterior);

        auditoriaPort.registrar(
                AccionAuditoria.ELIMINAR,
                "Album",
                albumId,
                albumId,
                origen,
                anterior,
                null
        );
    }

    /**
     * Sube o reemplaza la imagen de portada de un album y elimina la portada local previa si existia.
     *
     * @param albumId identificador del album
     * @param archivo archivo de imagen recibido
     * @param origen  canal de origen
     * @return album actualizado con la nueva {@code imagenUrl}
     */
    @Transactional(rollbackFor = Exception.class)
    public AlbumResponse subirPortada(Long albumId, MultipartFile archivo, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        String urlAnterior = album.getImagenUrl();
        String nuevaUrl = storageService.guardarImagen(archivo, "albumes");

        album.setImagenUrl(nuevaUrl);
        Album actualizado = albumRepository.save(album);
        storageService.eliminarSiEsLocal(urlAnterior);

        auditoriaPort.registrar(
                AccionAuditoria.SUBIR_FOTO,
                "Album",
                albumId,
                albumId,
                origen,
                urlAnterior,
                nuevaUrl
        );

        AlbumResumenResponse resumen = albumRepository.obtenerResumenPorAlbumId(albumId)
                .map(AlbumResumenResponse::fromProjection)
                .orElseGet(AlbumResumenResponse::vacio);
        return AlbumResponse.fromEntity(actualizado, resumen);
    }

    private Album buscarAlbumObligatorio(Long albumId) {
        return albumRepository.findById(albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Album no encontrado con id: " + albumId));
    }

    private void aplicarDatos(Album album, AlbumRequest request, String nombreLimpio) {
        album.setNombre(nombreLimpio);
        album.setEditorial(limpiarTextoOpcional(request.getEditorial()));
        album.setDescripcion(limpiarTextoOpcional(request.getDescripcion()));
        album.setImagenUrl(limpiarTextoOpcional(request.getImagenUrl()));
        album.setFechaLanzamiento(request.getFechaLanzamiento());
        album.setTipoLaminas(request.getTipoLaminas().trim());
    }

    private String limpiarTextoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    private String resumenTextoAlbum(Album album) {
        return "Album{nombre='" + album.getNombre() + "', fecha=" + album.getFechaLanzamiento() + "}";
    }
}
