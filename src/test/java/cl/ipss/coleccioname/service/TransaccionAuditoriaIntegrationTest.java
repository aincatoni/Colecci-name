package cl.ipss.coleccioname.service;

import cl.ipss.coleccioname.audit.AuditoriaEventoPort;
import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteItemRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteRequest;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.ModoCargaLote;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

/**
 * Pruebas de integracion transaccional para verificar rollback completo ante fallos de auditoria o lote.
 */
@SpringBootTest
@ActiveProfiles("test")
class TransaccionAuditoriaIntegrationTest {

    @Autowired
    private AlbumService albumService;

    @Autowired
    private LaminaService laminaService;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private AuditoriaEventoRepository auditoriaRepository;

    @MockitoSpyBean
    private AuditoriaEventoPort auditoriaPort;

    @AfterEach
    void limpiar() {
        laminaRepository.deleteAll();
        albumRepository.deleteAll();
        auditoriaRepository.deleteAll();
    }

    @Test
    void siFallaAuditoriaAlCrearAlbumDebeHacerRollbackCompleto() {
        AlbumRequest req = new AlbumRequest();
        req.setNombre("Album Rollback");
        req.setEditorial("Panini");
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        req.setTipoLaminas("Comunes");

        doThrow(new RuntimeException("Falla simulada en auditoria"))
                .when(auditoriaPort)
                .registrar(eq(AccionAuditoria.CREAR), eq("Album"), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> albumService.crear(req, "API"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Falla simulada");

        assertThat(albumRepository.count()).isZero();
        assertThat(auditoriaRepository.count()).isZero();
    }

    @Test
    void siFallaAuditoriaEnCargaMasivaDebeRevertirTodasLasLaminas() {
        Album album = crearAlbumBase("Album Lote Rollback");

        LaminaLoteRequest lote = new LaminaLoteRequest();
        lote.setModo(ModoCargaLote.CREAR_O_SUMAR);
        lote.setLaminas(List.of(
                crearItem("ARG-10", "Messi", 2),
                crearItem("CHI-01", "Escudo", 1)
        ));

        doThrow(new RuntimeException("Falla simulada en auditoria lote"))
                .when(auditoriaPort)
                .registrar(eq(AccionAuditoria.CARGA_MASIVA), eq("Lamina"), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> laminaService.cargarLote(album.getId(), lote, "API"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Falla simulada");

        assertThat(laminaRepository.countByAlbumId(album.getId())).isZero();
        assertThat(auditoriaRepository.count()).isZero();
    }

    @Test
    void siFallaSegundoItemEnModoSoloCrearDebeRevertirTodoElLote() {
        Album album = crearAlbumBase("Album Lote Atomico");
        Lamina yaExistente = new Lamina();
        yaExistente.setAlbum(album);
        yaExistente.setCodigo("CHI-01");
        yaExistente.setNombre("Escudo Chile");
        yaExistente.setTipoLamina(TipoLamina.HOLOGRAFICA);
        yaExistente.setCantidad(1);
        laminaRepository.save(yaExistente);

        LaminaLoteRequest lote = new LaminaLoteRequest();
        lote.setModo(ModoCargaLote.SOLO_CREAR);
        lote.setLaminas(List.of(
                crearItem("ARG-10", "Messi Nuevo", 2),
                crearItem("CHI-01", "Escudo Duplicado", 1)
        ));

        assertThatThrownBy(() -> laminaService.cargarLote(album.getId(), lote, "API"))
                .isInstanceOf(ConflictoNegocioException.class);

        assertThat(laminaRepository.countByAlbumId(album.getId())).isEqualTo(1L);
        assertThat(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(album.getId(), "ARG-10")).isFalse();
        assertThat(auditoriaRepository.count()).isZero();
    }

    private Album crearAlbumBase(String nombre) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setEditorial("Panini");
        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        album.setTipoLaminas("Comunes y Especiales");
        return albumRepository.save(album);
    }

    private LaminaLoteItemRequest crearItem(String codigo, String nombre, int cantidad) {
        LaminaLoteItemRequest item = new LaminaLoteItemRequest();
        item.setCodigo(codigo);
        item.setNombre(nombre);
        item.setTipoLamina(TipoLamina.COMUN);
        item.setCantidad(cantidad);
        return item;
    }
}
