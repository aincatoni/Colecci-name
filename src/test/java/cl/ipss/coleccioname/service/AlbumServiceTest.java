package cl.ipss.coleccioname.service;

import cl.ipss.coleccioname.audit.AuditoriaEventoPort;
import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.exception.RecursoNoEncontradoException;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AlbumResumenProjection;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de reglas de negocio y auditoria para {@link AlbumService}.
 */
@ExtendWith(MockitoExtension.class)
class AlbumServiceTest {

    @Mock
    private AlbumRepository albumRepository;

    @Mock
    private LaminaRepository laminaRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private AuditoriaEventoPort auditoriaPort;

    @InjectMocks
    private AlbumService albumService;

    @Test
    void debeCrearAlbumYRegistrarAuditoria() {
        AlbumRequest req = crearRequest("  Mundial 2026  ");
        when(albumRepository.existsByNombreIgnoreCase("Mundial 2026")).thenReturn(false);
        when(albumRepository.save(any(Album.class))).thenAnswer(inv -> {
            Album a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        AlbumResponse res = albumService.crear(req, "API");

        assertThat(res.getId()).isEqualTo(1L);
        assertThat(res.getNombre()).isEqualTo("Mundial 2026");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.CREAR), eq("Album"), eq(1L), eq(1L), eq("API"), any(), any());
    }

    @Test
    void debeRechazarCrearAlbumConNombreDuplicado() {
        AlbumRequest req = crearRequest("Mundial 2026");
        when(albumRepository.existsByNombreIgnoreCase("Mundial 2026")).thenReturn(true);

        assertThatThrownBy(() -> albumService.crear(req, "API"))
                .isInstanceOf(ConflictoNegocioException.class);
        verify(albumRepository, never()).save(any());
    }

    @Test
    void debeActualizarAlbumYValidarConflictoDeNombre() {
        Album existente = crearAlbumEntidad(1L, "Mundial 2026");
        when(albumRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(albumRepository.existsByNombreIgnoreCaseAndIdNot("Copa America", 1L)).thenReturn(true);

        AlbumRequest conflictoReq = crearRequest("Copa America");
        assertThatThrownBy(() -> albumService.actualizar(1L, conflictoReq, "API"))
                .isInstanceOf(ConflictoNegocioException.class);

        when(albumRepository.existsByNombreIgnoreCaseAndIdNot("Mundial 2026 Oficial", 1L)).thenReturn(false);
        when(albumRepository.save(any(Album.class))).thenAnswer(inv -> inv.getArgument(0));
        when(albumRepository.obtenerResumenPorAlbumId(1L)).thenReturn(Optional.empty());

        AlbumResponse actualizado = albumService.actualizar(1L, crearRequest("Mundial 2026 Oficial"), "WEB");
        assertThat(actualizado.getNombre()).isEqualTo("Mundial 2026 Oficial");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.ACTUALIZAR), eq("Album"), eq(1L), eq(1L), eq("WEB"), any(), any());
    }

    @Test
    void debeListarAlbumesConPorcentajeCalculadoYLanzar404SiNoExiste() {
        Album a1 = crearAlbumEntidad(1L, "Mundial 2026");
        AlbumResumenProjection proj = mock(AlbumResumenProjection.class);
        when(proj.getAlbumId()).thenReturn(1L);
        when(proj.getTotalLaminas()).thenReturn(4L);
        when(proj.getTenidas()).thenReturn(3L);
        when(proj.getFaltantes()).thenReturn(1L);
        when(proj.getConRepetidas()).thenReturn(2L);
        when(proj.getTotalEjemplaresRepetidos()).thenReturn(5L);

        when(albumRepository.findAllByOrderByIdAsc()).thenReturn(List.of(a1));
        when(albumRepository.obtenerResumenTodosLosAlbumes()).thenReturn(List.of(proj));

        List<AlbumResponse> lista = albumService.listar(null);
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).getResumen().getPorcentajeCompletado()).isEqualTo(75.0);

        when(albumRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> albumService.obtenerPorId(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void debeBloquearEliminacionConLaminasSinForzarYEliminarEnCascadaConForzar() {
        Album album = crearAlbumEntidad(1L, "Mundial 2026");
        album.setImagenUrl("/uploads/albumes/portada.png");
        when(albumRepository.findById(1L)).thenReturn(Optional.of(album));
        when(laminaRepository.countByAlbumId(1L)).thenReturn(2L);

        assertThatThrownBy(() -> albumService.eliminar(1L, false, "API"))
                .isInstanceOf(ConflictoNegocioException.class);
        verify(albumRepository, never()).delete(any());

        Lamina lam = new Lamina();
        lam.setImagenUrl("/uploads/laminas/foto.png");
        when(laminaRepository.findByAlbumIdOrderByIdAsc(1L)).thenReturn(List.of(lam));

        albumService.eliminar(1L, true, "API");

        verify(laminaRepository).deleteByAlbumId(1L);
        verify(albumRepository).delete(album);
        verify(storageService).eliminarSiEsLocal("/uploads/laminas/foto.png");
        verify(storageService).eliminarSiEsLocal("/uploads/albumes/portada.png");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.ELIMINAR), eq("Album"), eq(1L), eq(1L), eq("API"), any(), any());
    }

    @Test
    void debeSubirPortadaReemplazandoLocalPreviaYAuditar() {
        Album album = crearAlbumEntidad(1L, "Mundial 2026");
        album.setImagenUrl("/uploads/albumes/vieja.png");
        MockMultipartFile archivo = new MockMultipartFile("archivo", "nueva.png", "image/png", new byte[]{1, 2, 3});

        when(albumRepository.findById(1L)).thenReturn(Optional.of(album));
        when(storageService.guardarImagen(archivo, "albumes")).thenReturn("/uploads/albumes/nueva.png");
        when(albumRepository.save(any(Album.class))).thenAnswer(inv -> inv.getArgument(0));
        when(albumRepository.obtenerResumenPorAlbumId(1L)).thenReturn(Optional.empty());

        AlbumResponse res = albumService.subirPortada(1L, archivo, "API");

        assertThat(res.getImagenUrl()).isEqualTo("/uploads/albumes/nueva.png");
        verify(storageService).eliminarSiEsLocal("/uploads/albumes/vieja.png");
        verify(auditoriaPort).registrar(eq(AccionAuditoria.SUBIR_FOTO), eq("Album"), eq(1L), eq(1L), eq("API"), any(), any());
    }

    private AlbumRequest crearRequest(String nombre) {
        AlbumRequest req = new AlbumRequest();
        req.setNombre(nombre);
        req.setEditorial("Panini");
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        req.setTipoLaminas("Comunes y Especiales");
        return req;
    }

    private Album crearAlbumEntidad(Long id, String nombre) {
        Album album = new Album();
        album.setId(id);
        album.setNombre(nombre);
        album.setEditorial("Panini");
        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        album.setTipoLaminas("Comunes y Especiales");
        return album;
    }
}
