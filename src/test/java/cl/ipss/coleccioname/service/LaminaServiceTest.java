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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de reglas de negocio, lote, faltantes, repetidas y fotos para {@link LaminaService}.
 */
@ExtendWith(MockitoExtension.class)
class LaminaServiceTest {

    @Mock
    private LaminaRepository laminaRepository;

    @Mock
    private AlbumRepository albumRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private AuditoriaEventoPort auditoriaPort;

    @InjectMocks
    private LaminaService laminaService;

    @Test
    void debeCrearLaminaNormalizandoCodigoYValidandoFechaYDuplicados() {
        Album album = crearAlbum(1L, LocalDate.of(2026, 3, 15));
        when(albumRepository.findById(1L)).thenReturn(Optional.of(album));

        LaminaRequest req = crearLaminaRequest(" arg-10 ", 2);
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 16));
        when(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(1L, "ARG-10")).thenReturn(false);
        when(laminaRepository.save(any(Lamina.class))).thenAnswer(inv -> {
            Lamina l = inv.getArgument(0);
            l.setId(10L);
            return l;
        });

        LaminaResponse res = laminaService.crear(1L, req, "API");
        assertThat(res.getCodigo()).isEqualTo("ARG-10");
        assertThat(res.getEstado()).isEqualTo(EstadoLamina.REPETIDA);
        assertThat(res.getCantidadRepetidas()).isEqualTo(1);
        verify(auditoriaPort).registrar(eq(AccionAuditoria.CREAR), eq("Lamina"), eq(10L), eq(1L), eq("API"), any(), any());

        // Codigo duplicado -> 409
        when(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(1L, "ARG-10")).thenReturn(true);
        assertThatThrownBy(() -> laminaService.crear(1L, req, "API"))
                .isInstanceOf(ConflictoNegocioException.class);

        // Fecha anterior al album -> 400
        when(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(1L, "ARG-10")).thenReturn(false);
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 14));
        assertThatThrownBy(() -> laminaService.crear(1L, req, "API"))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void debeAjustarCantidadConDeltaOValorAbsolutoYRechazarNegativo() {
        Album album = crearAlbum(1L, LocalDate.of(2026, 3, 15));
        Lamina lamina = crearLaminaEntidad(5L, album, "ARG-10", 1);
        when(laminaRepository.findByIdAndAlbumId(5L, 1L)).thenReturn(Optional.of(lamina));
        when(laminaRepository.save(any(Lamina.class))).thenAnswer(inv -> inv.getArgument(0));

        AjusteCantidadRequest masUno = new AjusteCantidadRequest();
        masUno.setDelta(1);
        LaminaResponse trasMasUno = laminaService.ajustarCantidad(1L, 5L, masUno, "WEB");
        assertThat(trasMasUno.getCantidad()).isEqualTo(2);
        assertThat(trasMasUno.getEstado()).isEqualTo(EstadoLamina.REPETIDA);

        AjusteCantidadRequest negativa = new AjusteCantidadRequest();
        negativa.setDelta(-10);
        assertThatThrownBy(() -> laminaService.ajustarCantidad(1L, 5L, negativa, "API"))
                .isInstanceOf(ReglaNegocioException.class);

        AjusteCantidadRequest vacia = new AjusteCantidadRequest();
        assertThatThrownBy(() -> laminaService.ajustarCantidad(1L, 5L, vacia, "API"))
                .isInstanceOf(ReglaNegocioException.class);

        AjusteCantidadRequest ambigua = new AjusteCantidadRequest();
        ambigua.setDelta(1);
        ambigua.setCantidad(3);
        assertThatThrownBy(() -> laminaService.ajustarCantidad(1L, 5L, ambigua, "API"))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void debeCargarLoteEnModosConfiguradosYRechazarDuplicadosEnPayload() {
        Album album = crearAlbum(1L, LocalDate.of(2026, 3, 15));
        when(albumRepository.findById(1L)).thenReturn(Optional.of(album));

        // Duplicado en payload
        LaminaLoteRequest duplicadoPayload = new LaminaLoteRequest();
        duplicadoPayload.setModo(ModoCargaLote.CREAR_O_SUMAR);
        duplicadoPayload.setLaminas(List.of(
                crearItemLote("arg-10", "Messi", 1),
                crearItemLote("ARG-10", "Messi Rep", 2)
        ));
        assertThatThrownBy(() -> laminaService.cargarLote(1L, duplicadoPayload, "API"))
                .isInstanceOf(ReglaNegocioException.class);

        // CREAR_O_SUMAR: una nueva y una existente
        Lamina existente = crearLaminaEntidad(2L, album, "CHI-01", 1);
        when(laminaRepository.findByAlbumIdAndCodigoIgnoreCase(1L, "ARG-10")).thenReturn(Optional.empty());
        when(laminaRepository.findByAlbumIdAndCodigoIgnoreCase(1L, "CHI-01")).thenReturn(Optional.of(existente));
        when(laminaRepository.save(any(Lamina.class))).thenAnswer(inv -> {
            Lamina l = inv.getArgument(0);
            if (l.getId() == null) {
                l.setId(3L);
            }
            return l;
        });

        LaminaLoteRequest loteSumar = new LaminaLoteRequest();
        loteSumar.setModo(ModoCargaLote.CREAR_O_SUMAR);
        loteSumar.setLaminas(List.of(
                crearItemLote("ARG-10", "Messi", 3),
                crearItemLote("CHI-01", "Escudo Chile", 2)
        ));

        LoteResultadoResponse resultado = laminaService.cargarLote(1L, loteSumar, "API");
        assertThat(resultado.getTotalProcesadas()).isEqualTo(2);
        assertThat(resultado.getCreadas()).isEqualTo(1);
        assertThat(resultado.getActualizadas()).isEqualTo(1);
        assertThat(existente.getCantidad()).isEqualTo(3);
        verify(auditoriaPort).registrar(eq(AccionAuditoria.CARGA_MASIVA), eq("Lamina"), isNull(), eq(1L), eq("API"), any(), any());

        // SOLO_CREAR con codigo existente -> 409
        LaminaLoteRequest soloCrear = new LaminaLoteRequest();
        soloCrear.setModo(ModoCargaLote.SOLO_CREAR);
        soloCrear.setLaminas(List.of(crearItemLote("CHI-01", "Escudo Chile", 1)));
        assertThatThrownBy(() -> laminaService.cargarLote(1L, soloCrear, "API"))
                .isInstanceOf(ConflictoNegocioException.class);
    }

    @Test
    void debeListarFaltantesYRepetidasPorAlbumYGlobales() {
        Album album = crearAlbum(1L, LocalDate.of(2026, 3, 15));
        Lamina faltante = crearLaminaEntidad(1L, album, "CHI-01", 0);
        Lamina repetida1 = crearLaminaEntidad(2L, album, "ARG-10", 3);
        Lamina repetida2 = crearLaminaEntidad(3L, album, "BRA-09", 4);

        when(albumRepository.findById(1L)).thenReturn(Optional.of(album));
        when(laminaRepository.findByAlbumIdAndCantidadOrderByIdAsc(1L, 0)).thenReturn(List.of(faltante));
        when(laminaRepository.findByAlbumIdAndCantidadGreaterThanOrderByIdAsc(1L, 1)).thenReturn(List.of(repetida1, repetida2));

        FaltantesResponse faltantesRes = laminaService.listarFaltantesPorAlbum(1L);
        assertThat(faltantesRes.getTotalFaltantes()).isEqualTo(1);
        assertThat(faltantesRes.getLaminas().get(0).getCodigo()).isEqualTo("CHI-01");

        RepetidasResponse repetidasRes = laminaService.listarRepetidasPorAlbum(1L);
        assertThat(repetidasRes.getTotalLaminasRepetidas()).isEqualTo(2);
        assertThat(repetidasRes.getTotalEjemplaresRepetidos()).isEqualTo(5);
        assertThat(repetidasRes.getLaminas().get(0).getCantidadRepetidas()).isEqualTo(2);

        when(laminaRepository.findByCantidadOrderByAlbumIdAscIdAsc(0)).thenReturn(List.of(faltante));
        when(laminaRepository.findByCantidadGreaterThanOrderByAlbumIdAscIdAsc(1)).thenReturn(List.of(repetida1));
        assertThat(laminaService.listarFaltantesGlobales().getTotalFaltantes()).isEqualTo(1);
        assertThat(laminaService.listarRepetidasGlobales().getTotalEjemplaresRepetidos()).isEqualTo(2);
    }

    @Test
    void debeSubirYEliminarFotoDeLaminaConAuditoria() {
        Album album = crearAlbum(1L, LocalDate.of(2026, 3, 15));
        Lamina lamina = crearLaminaEntidad(5L, album, "ARG-10", 1);
        lamina.setImagenUrl("/uploads/laminas/old.png");

        MockMultipartFile file = new MockMultipartFile("archivo", "new.png", "image/png", new byte[]{1, 2});
        when(laminaRepository.findByIdAndAlbumId(5L, 1L)).thenReturn(Optional.of(lamina));
        when(storageService.guardarImagen(file, "laminas")).thenReturn("/uploads/laminas/new.png");
        when(laminaRepository.save(any(Lamina.class))).thenAnswer(inv -> inv.getArgument(0));

        LaminaResponse subida = laminaService.subirFoto(1L, 5L, file, "API");
        assertThat(subida.getImagenUrl()).isEqualTo("/uploads/laminas/new.png");
        verify(storageService).eliminarSiEsLocal("/uploads/laminas/old.png");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.SUBIR_FOTO), eq("Lamina"), eq(5L), eq(1L), eq("API"), any(), any());

        LaminaResponse borrada = laminaService.eliminarFoto(1L, 5L, "API");
        assertThat(borrada.getImagenUrl()).isNull();
        verify(storageService).eliminarSiEsLocal("/uploads/laminas/new.png");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.ELIMINAR_FOTO), eq("Lamina"), eq(5L), eq(1L), eq("API"), any(), any());
    }

    private Album crearAlbum(Long id, LocalDate fecha) {
        Album a = new Album();
        a.setId(id);
        a.setNombre("Mundial 2026");
        a.setFechaLanzamiento(fecha);
        a.setTipoLaminas("Comunes y Doradas");
        return a;
    }

    private LaminaRequest crearLaminaRequest(String codigo, int cantidad) {
        LaminaRequest req = new LaminaRequest();
        req.setCodigo(codigo);
        req.setNombre("Lionel Messi");
        req.setTipoLamina(TipoLamina.DORADA);
        req.setCantidad(cantidad);
        return req;
    }

    private LaminaLoteItemRequest crearItemLote(String codigo, String nombre, int cantidad) {
        LaminaLoteItemRequest item = new LaminaLoteItemRequest();
        item.setCodigo(codigo);
        item.setNombre(nombre);
        item.setTipoLamina(TipoLamina.COMUN);
        item.setCantidad(cantidad);
        return item;
    }

    private Lamina crearLaminaEntidad(Long id, Album album, String codigo, int cantidad) {
        Lamina l = new Lamina();
        l.setId(id);
        l.setAlbum(album);
        l.setCodigo(codigo);
        l.setNombre("Lamina " + codigo);
        l.setTipoLamina(TipoLamina.DORADA);
        l.setCantidad(cantidad);
        return l;
    }
}
