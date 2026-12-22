package cl.ipss.coleccioname.service;

import cl.ipss.coleccioname.audit.AuditoriaEventoPort;
import cl.ipss.coleccioname.dto.request.AjusteCantidadRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteItemRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.dto.response.FaltantesResponse;
import cl.ipss.coleccioname.dto.response.LaminaResponse;
import cl.ipss.coleccioname.dto.response.LoteResultadoResponse;
import cl.ipss.coleccioname.dto.response.RepetidasResponse;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.exception.RecursoNoEncontradoException;
import cl.ipss.coleccioname.exception.ReglaNegocioException;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.ModoCargaLote;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import cl.ipss.coleccioname.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Servicio de negocio para la gestion de laminas, carga masiva atomica,
 * ajuste de cantidades, fotos opcionales y listados de faltantes y repetidas.
 */
@Service
@RequiredArgsConstructor
public class LaminaService {

    private final LaminaRepository laminaRepository;
    private final AlbumRepository albumRepository;
    private final StorageService storageService;
    private final AuditoriaEventoPort auditoriaPort;

    /**
     * Lista las laminas de un album aplicando filtros opcionales combinados.
     *
     * @param albumId    identificador del album
     * @param estado     estado derivado opcional
     * @param tipoLamina tipo de lamina opcional
     * @param seccion    fragmento de seccion opcional
     * @param q          texto de busqueda en codigo, nombre o seccion
     * @return laminas coincidentes
     */
    @Transactional(readOnly = true)
    public List<LaminaResponse> listarPorAlbum(Long albumId,
                                               EstadoLamina estado,
                                               TipoLamina tipoLamina,
                                               String seccion,
                                               String q) {
        Album album = buscarAlbumObligatorio(albumId);
        List<Lamina> laminas = laminaRepository.buscarConFiltros(
                albumId,
                estado,
                tipoLamina,
                limpiarTextoOpcional(seccion),
                limpiarTextoOpcional(q)
        );
        return laminas.stream()
                .map(lamina -> LaminaResponse.fromEntity(lamina, album.getNombre()))
                .toList();
    }

    /**
     * Lista las secciones distintas presentes en un album para poblar el selector de filtros.
     *
     * @param albumId identificador del album
     * @return secciones distintas ordenadas sin distinguir mayusculas
     */
    @Transactional(readOnly = true)
    public List<String> listarSeccionesPorAlbum(Long albumId) {
        buscarAlbumObligatorio(albumId);
        return laminaRepository.findSeccionesDistintasPorAlbum(albumId).stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    /**
     * Obtiene el detalle de una lamina verificando pertenencia al album indicado.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @return detalle de la lamina
     */
    @Transactional(readOnly = true)
    public LaminaResponse obtenerPorId(Long albumId, Long laminaId) {
        Album album = buscarAlbumObligatorio(albumId);
        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        return LaminaResponse.fromEntity(lamina, album.getNombre());
    }

    /**
     * Crea una nueva lamina dentro de un album validando codigo unico y fecha de lanzamiento.
     *
     * @param albumId identificador del album
     * @param request datos de la lamina
     * @param origen  canal de origen
     * @return lamina creada
     */
    @Transactional(rollbackFor = Exception.class)
    public LaminaResponse crear(Long albumId, LaminaRequest request, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        String codigoNormalizado = normalizarCodigo(request.getCodigo());

        if (laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(albumId, codigoNormalizado)) {
            throw new ConflictoNegocioException(
                    "Ya existe una lamina con el codigo '" + codigoNormalizado + "' en este album");
        }
        validarFechaContraAlbum(request.getFechaLanzamiento(), album);

        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        aplicarDatos(
                lamina,
                codigoNormalizado,
                request.getNumeroOrden(),
                request.getNombre(),
                request.getTipoLamina(),
                request.getSeccion(),
                request.getFechaLanzamiento(),
                request.getImagenUrl(),
                request.getCantidad() != null ? request.getCantidad() : 0
        );

        Lamina guardada = laminaRepository.save(lamina);
        auditoriaPort.registrar(
                AccionAuditoria.CREAR,
                "Lamina",
                guardada.getId(),
                albumId,
                origen,
                null,
                resumenTextoLamina(guardada)
        );
        return LaminaResponse.fromEntity(guardada, album.getNombre());
    }

    /**
     * Actualiza los datos de una lamina existente dentro de un album.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param request  datos actualizados
     * @param origen   canal de origen
     * @return lamina actualizada
     */
    @Transactional(rollbackFor = Exception.class)
    public LaminaResponse actualizar(Long albumId, Long laminaId, LaminaRequest request, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        String codigoNormalizado = normalizarCodigo(request.getCodigo());

        if (laminaRepository.existsByAlbumIdAndCodigoIgnoreCaseAndIdNot(albumId, codigoNormalizado, laminaId)) {
            throw new ConflictoNegocioException(
                    "Ya existe otra lamina con el codigo '" + codigoNormalizado + "' en este album");
        }
        validarFechaContraAlbum(request.getFechaLanzamiento(), album);

        String anterior = resumenTextoLamina(lamina);
        aplicarDatos(
                lamina,
                codigoNormalizado,
                request.getNumeroOrden(),
                request.getNombre(),
                request.getTipoLamina(),
                request.getSeccion(),
                request.getFechaLanzamiento(),
                request.getImagenUrl(),
                request.getCantidad() != null ? request.getCantidad() : 0
        );

        Lamina actualizada = laminaRepository.save(lamina);
        auditoriaPort.registrar(
                AccionAuditoria.ACTUALIZAR,
                "Lamina",
                actualizada.getId(),
                albumId,
                origen,
                anterior,
                resumenTextoLamina(actualizada)
        );
        return LaminaResponse.fromEntity(actualizada, album.getNombre());
    }

    /**
     * Elimina una lamina del album y su archivo local asociado si existe.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param origen   canal de origen
     */
    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long albumId, Long laminaId, String origen) {
        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        String anterior = resumenTextoLamina(lamina);
        String fotoAnterior = lamina.getImagenUrl();

        laminaRepository.delete(lamina);
        storageService.eliminarSiEsLocal(fotoAnterior);

        auditoriaPort.registrar(
                AccionAuditoria.ELIMINAR,
                "Lamina",
                laminaId,
                albumId,
                origen,
                anterior,
                null
        );
    }

    /**
     * Ajusta rapidamente la cantidad poseida de una lamina mediante {@code delta} (+1/-1) o {@code cantidad} absoluta.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param request  parametros de ajuste
     * @param origen   canal de origen
     * @return lamina con su nueva cantidad y estado derivado
     */
    @Transactional(rollbackFor = Exception.class)
    public LaminaResponse ajustarCantidad(Long albumId, Long laminaId, AjusteCantidadRequest request, String origen) {
        boolean tieneDelta = request.getDelta() != null;
        boolean tieneCantidad = request.getCantidad() != null;

        if (tieneDelta == tieneCantidad) {
            throw new ReglaNegocioException("cantidad", "Debe indicar exactamente 'delta' o 'cantidad', pero no ambos");
        }

        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        int cantidadAnterior = lamina.getCantidad();
        int nuevaCantidad = tieneDelta ? cantidadAnterior + request.getDelta() : request.getCantidad();

        if (nuevaCantidad < 0) {
            throw new ReglaNegocioException("cantidad", "La cantidad resultante no puede ser negativa");
        }

        lamina.setCantidad(nuevaCantidad);
        Lamina actualizada = laminaRepository.save(lamina);

        auditoriaPort.registrar(
                AccionAuditoria.ACTUALIZAR_CANTIDAD,
                "Lamina",
                actualizada.getId(),
                albumId,
                origen,
                "cantidad=" + cantidadAnterior,
                "cantidad=" + nuevaCantidad + " (" + actualizada.getEstado() + ")"
        );
        return LaminaResponse.fromEntity(actualizada);
    }

    /**
     * Procesa una carga masiva atomica de laminas sobre un album segun el {@link ModoCargaLote} indicado.
     * Ante cualquier error de negocio o auditoria, la transaccion completa hace rollback.
     *
     * @param albumId identificador del album
     * @param request listado de laminas y modo de carga
     * @param origen  canal de origen
     * @return resumen con conteos de creadas/actualizadas y el detalle procesado
     */
    @Transactional(rollbackFor = Exception.class)
    public LoteResultadoResponse cargarLote(Long albumId, LaminaLoteRequest request, String origen) {
        Album album = buscarAlbumObligatorio(albumId);
        ModoCargaLote modo = request.getModo() != null ? request.getModo() : ModoCargaLote.CREAR_O_SUMAR;

        Set<String> codigosEnLote = new HashSet<>();
        for (LaminaLoteItemRequest item : request.getLaminas()) {
            String codigo = normalizarCodigo(item.getCodigo());
            if (!codigosEnLote.add(codigo)) {
                throw new ReglaNegocioException("laminas", "Codigo duplicado dentro del mismo lote: " + codigo);
            }
        }

        int creadas = 0;
        int actualizadas = 0;
        List<LaminaResponse> respuestas = new ArrayList<>();

        for (LaminaLoteItemRequest item : request.getLaminas()) {
            String codigo = normalizarCodigo(item.getCodigo());
            validarFechaContraAlbum(item.getFechaLanzamiento(), album);
            int cantidadItem = item.getCantidad() != null ? item.getCantidad() : 0;

            Lamina existente = laminaRepository.findByAlbumIdAndCodigoIgnoreCase(albumId, codigo).orElse(null);
            if (existente == null) {
                Lamina nueva = new Lamina();
                nueva.setAlbum(album);
                aplicarDatos(
                        nueva,
                        codigo,
                        item.getNumeroOrden(),
                        item.getNombre(),
                        item.getTipoLamina(),
                        item.getSeccion(),
                        item.getFechaLanzamiento(),
                        item.getImagenUrl(),
                        cantidadItem
                );
                Lamina guardada = laminaRepository.save(nueva);
                creadas++;
                respuestas.add(LaminaResponse.fromEntity(guardada, album.getNombre()));
            } else {
                if (modo == ModoCargaLote.SOLO_CREAR) {
                    throw new ConflictoNegocioException(
                            "La lamina con codigo '" + codigo + "' ya existe en el album (modo SOLO_CREAR)");
                }
                int cantidadFinal = (modo == ModoCargaLote.CREAR_O_SUMAR)
                        ? existente.getCantidad() + cantidadItem
                        : cantidadItem;
                aplicarDatos(
                        existente,
                        codigo,
                        item.getNumeroOrden() != null ? item.getNumeroOrden() : existente.getNumeroOrden(),
                        item.getNombre(),
                        item.getTipoLamina(),
                        item.getSeccion() != null ? item.getSeccion() : existente.getSeccion(),
                        item.getFechaLanzamiento() != null ? item.getFechaLanzamiento() : existente.getFechaLanzamiento(),
                        item.getImagenUrl() != null ? item.getImagenUrl() : existente.getImagenUrl(),
                        cantidadFinal
                );
                Lamina guardada = laminaRepository.save(existente);
                actualizadas++;
                respuestas.add(LaminaResponse.fromEntity(guardada, album.getNombre()));
            }
        }

        auditoriaPort.registrar(
                AccionAuditoria.CARGA_MASIVA,
                "Lamina",
                null,
                albumId,
                origen,
                null,
                "modo=" + modo + ", total=" + respuestas.size() + ", creadas=" + creadas + ", actualizadas=" + actualizadas
        );

        return LoteResultadoResponse.builder()
                .albumId(albumId)
                .modo(modo)
                .totalProcesadas(respuestas.size())
                .creadas(creadas)
                .actualizadas(actualizadas)
                .laminas(respuestas)
                .build();
    }

    /**
     * Sube o reemplaza la foto opcional de una lamina y elimina el archivo local previo si existia.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param archivo  archivo de imagen recibido
     * @param origen   canal de origen
     * @return lamina actualizada con la nueva {@code imagenUrl}
     */
    @Transactional(rollbackFor = Exception.class)
    public LaminaResponse subirFoto(Long albumId, Long laminaId, MultipartFile archivo, String origen) {
        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        String urlAnterior = lamina.getImagenUrl();
        String nuevaUrl = storageService.guardarImagen(archivo, "laminas");

        lamina.setImagenUrl(nuevaUrl);
        Lamina actualizada = laminaRepository.save(lamina);
        storageService.eliminarSiEsLocal(urlAnterior);

        auditoriaPort.registrar(
                AccionAuditoria.SUBIR_FOTO,
                "Lamina",
                laminaId,
                albumId,
                origen,
                urlAnterior,
                nuevaUrl
        );
        return LaminaResponse.fromEntity(actualizada);
    }

    /**
     * Elimina la foto opcional de una lamina sin borrar la lamina.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param origen   canal de origen
     * @return lamina actualizada con {@code imagenUrl = null}
     */
    @Transactional(rollbackFor = Exception.class)
    public LaminaResponse eliminarFoto(Long albumId, Long laminaId, String origen) {
        Lamina lamina = buscarLaminaDeAlbumObligatoria(albumId, laminaId);
        String urlAnterior = lamina.getImagenUrl();

        lamina.setImagenUrl(null);
        Lamina actualizada = laminaRepository.save(lamina);
        storageService.eliminarSiEsLocal(urlAnterior);

        auditoriaPort.registrar(
                AccionAuditoria.ELIMINAR_FOTO,
                "Lamina",
                laminaId,
                albumId,
                origen,
                urlAnterior,
                null
        );
        return LaminaResponse.fromEntity(actualizada);
    }

    /**
     * Lista las laminas faltantes ({@code cantidad == 0}) de un album especifico.
     *
     * @param albumId identificador del album
     * @return respuesta con el total y listado de faltantes
     */
    @Transactional(readOnly = true)
    public FaltantesResponse listarFaltantesPorAlbum(Long albumId) {
        Album album = buscarAlbumObligatorio(albumId);
        List<FaltantesResponse.FaltanteItemResponse> items = laminaRepository
                .findByAlbumIdAndCantidadOrderByIdAsc(albumId, 0)
                .stream()
                .map(lamina -> FaltantesResponse.FaltanteItemResponse.fromEntity(lamina, album.getNombre()))
                .toList();

        return FaltantesResponse.builder()
                .albumId(album.getId())
                .albumNombre(album.getNombre())
                .totalFaltantes(items.size())
                .laminas(items)
                .build();
    }

    /**
     * Lista las laminas repetidas ({@code cantidad >= 2}) de un album con conteo por lamina y total acumulado.
     *
     * @param albumId identificador del album
     * @return respuesta con totales y listado de repetidas
     */
    @Transactional(readOnly = true)
    public RepetidasResponse listarRepetidasPorAlbum(Long albumId) {
        Album album = buscarAlbumObligatorio(albumId);
        List<RepetidasResponse.RepetidaItemResponse> items = laminaRepository
                .findByAlbumIdAndCantidadGreaterThanOrderByIdAsc(albumId, 1)
                .stream()
                .map(lamina -> RepetidasResponse.RepetidaItemResponse.fromEntity(lamina, album.getNombre()))
                .toList();

        int totalEjemplares = items.stream()
                .mapToInt(RepetidasResponse.RepetidaItemResponse::getCantidadRepetidas)
                .sum();

        return RepetidasResponse.builder()
                .albumId(album.getId())
                .albumNombre(album.getNombre())
                .totalLaminasRepetidas(items.size())
                .totalEjemplaresRepetidos(totalEjemplares)
                .laminas(items)
                .build();
    }

    /**
     * Lista globalmente todas las laminas faltantes en todos los albumes.
     *
     * @return respuesta consolidada de faltantes globales
     */
    @Transactional(readOnly = true)
    public FaltantesResponse listarFaltantesGlobales() {
        List<FaltantesResponse.FaltanteItemResponse> items = laminaRepository
                .findByCantidadOrderByAlbumIdAscIdAsc(0)
                .stream()
                .map(lamina -> FaltantesResponse.FaltanteItemResponse.fromEntity(
                        lamina,
                        lamina.getAlbum() != null ? lamina.getAlbum().getNombre() : null))
                .toList();

        return FaltantesResponse.builder()
                .albumId(null)
                .albumNombre(null)
                .totalFaltantes(items.size())
                .laminas(items)
                .build();
    }

    /**
     * Lista globalmente todas las laminas repetidas en todos los albumes.
     *
     * @return respuesta consolidada de repetidas globales
     */
    @Transactional(readOnly = true)
    public RepetidasResponse listarRepetidasGlobales() {
        List<RepetidasResponse.RepetidaItemResponse> items = laminaRepository
                .findByCantidadGreaterThanOrderByAlbumIdAscIdAsc(1)
                .stream()
                .map(lamina -> RepetidasResponse.RepetidaItemResponse.fromEntity(
                        lamina,
                        lamina.getAlbum() != null ? lamina.getAlbum().getNombre() : null))
                .toList();

        int totalEjemplares = items.stream()
                .mapToInt(RepetidasResponse.RepetidaItemResponse::getCantidadRepetidas)
                .sum();

        return RepetidasResponse.builder()
                .albumId(null)
                .albumNombre(null)
                .totalLaminasRepetidas(items.size())
                .totalEjemplaresRepetidos(totalEjemplares)
                .laminas(items)
                .build();
    }

    private Album buscarAlbumObligatorio(Long albumId) {
        return albumRepository.findById(albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Album no encontrado con id: " + albumId));
    }

    private Lamina buscarLaminaDeAlbumObligatoria(Long albumId, Long laminaId) {
        return laminaRepository.findByIdAndAlbumId(laminaId, albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Lamina " + laminaId + " no encontrada en el album " + albumId));
    }

    private void validarFechaContraAlbum(LocalDate fechaLamina, Album album) {
        if (fechaLamina != null && album.getFechaLanzamiento() != null
                && fechaLamina.isBefore(album.getFechaLanzamiento())) {
            throw new ReglaNegocioException(
                    "fechaLanzamiento",
                    "La fecha de lanzamiento de la lamina no puede ser anterior a la del album ("
                            + album.getFechaLanzamiento() + ")");
        }
    }

    private void aplicarDatos(Lamina lamina,
                              String codigoNormalizado,
                              Integer numeroOrden,
                              String nombre,
                              TipoLamina tipoLamina,
                              String seccion,
                              LocalDate fechaLanzamiento,
                              String imagenUrl,
                              int cantidad) {
        lamina.setCodigo(codigoNormalizado);
        lamina.setNumeroOrden(numeroOrden);
        lamina.setNombre(nombre.trim());
        lamina.setTipoLamina(tipoLamina);
        lamina.setSeccion(limpiarTextoOpcional(seccion));
        lamina.setFechaLanzamiento(fechaLanzamiento);
        lamina.setImagenUrl(limpiarTextoOpcional(imagenUrl));
        lamina.setCantidad(cantidad);
    }

    private String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    private String limpiarTextoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    private String resumenTextoLamina(Lamina lamina) {
        return "Lamina{codigo='" + lamina.getCodigo() + "', nombre='" + lamina.getNombre()
                + "', cantidad=" + lamina.getCantidad() + "}";
    }
}
