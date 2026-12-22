package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LaminaWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private AuditoriaEventoRepository auditoriaEventoRepository;

    private Album album;

    @BeforeEach
    void limpiarBase() {
        auditoriaEventoRepository.deleteAll();
        laminaRepository.deleteAll();
        albumRepository.deleteAll();

        Album a = new Album();
        a.setNombre("Mundial 2026");
        a.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        a.setTipoLaminas("Comunes, Especiales y Doradas");
        album = albumRepository.save(a);
    }

    @Test
    void crearLaminaConFotoOpcionalYAuditoriaWeb() throws Exception {
        mockMvc.perform(get("/albumes/{albumId}/laminas/nueva", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/formulario"));

        MockMultipartFile foto = new MockMultipartFile(
                "foto",
                "messi.png",
                "image/png",
                new byte[]{1, 2, 3, 4}
        );

        mockMvc.perform(multipart("/albumes/{albumId}/laminas", album.getId())
                        .file(foto)
                        .param("codigo", "ARG-10")
                        .param("numeroOrden", "10")
                        .param("nombre", "Lionel Messi")
                        .param("tipoLamina", "DORADA")
                        .param("seccion", "Argentina")
                        .param("fechaLanzamiento", "2026-03-15")
                        .param("cantidad", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        Lamina guardada = laminaRepository.findByAlbumIdAndCodigoIgnoreCase(album.getId(), "ARG-10").orElseThrow();
        assertThat(guardada.getImagenUrl()).startsWith("/uploads/laminas/");
        assertThat(auditoriaEventoRepository.findAllByOrderByFechaHoraDescIdDesc())
                .anyMatch(e -> "WEB".equals(e.getOrigen()) && "Lamina".equals(e.getEntidad()));
    }

    @Test
    void crearLaminaInvalidaOFechaAnteriorConservaDatosYRetornaFormulario() throws Exception {
        mockMvc.perform(post("/albumes/{albumId}/laminas", album.getId())
                        .param("codigo", "INVALIDO CON ESPACIOS")
                        .param("nombre", "Jugador Prueba")
                        .param("tipoLamina", "COMUN")
                        .param("cantidad", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/formulario"))
                .andExpect(model().attributeHasFieldErrors("laminaRequest", "codigo"))
                .andExpect(content().string(containsString("Jugador Prueba")));

        mockMvc.perform(post("/albumes/{albumId}/laminas", album.getId())
                        .param("codigo", "ARG-11")
                        .param("nombre", "Jugador Fecha Mala")
                        .param("tipoLamina", "COMUN")
                        .param("fechaLanzamiento", "2026-03-01")
                        .param("cantidad", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/formulario"))
                .andExpect(model().attributeHasFieldErrors("laminaRequest", "fechaLanzamiento"))
                .andExpect(content().string(containsString("Jugador Fecha Mala")));
    }

    @Test
    void editarLaminaYEliminarFoto() throws Exception {
        Lamina lamina = crearLamina("CHI-07", "Alexis Sanchez", TipoLamina.ESPECIAL, 1);
        lamina.setImagenUrl("https://ejemplo.cl/alexis.png");
        lamina = laminaRepository.save(lamina);

        mockMvc.perform(get("/albumes/{albumId}/laminas/{laminaId}/editar", album.getId(), lamina.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/formulario"));

        mockMvc.perform(post("/albumes/{albumId}/laminas/{laminaId}", album.getId(), lamina.getId())
                        .param("codigo", "CHI-07")
                        .param("nombre", "Alexis Sanchez Editado")
                        .param("tipoLamina", "ESPECIAL")
                        .param("cantidad", "1")
                        .param("eliminarFoto", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        Lamina actualizada = laminaRepository.findById(lamina.getId()).orElseThrow();
        assertThat(actualizada.getNombre()).isEqualTo("Alexis Sanchez Editado");
        assertThat(actualizada.getImagenUrl()).isNull();
    }

    @Test
    void ajustarCantidadIncrementoYErrorNegativo() throws Exception {
        Lamina lamina = crearLamina("BRA-09", "Delantero Brasil", TipoLamina.COMUN, 1);

        mockMvc.perform(post("/albumes/{albumId}/laminas/{laminaId}/cantidad", album.getId(), lamina.getId())
                        .param("delta", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(laminaRepository.findById(lamina.getId()).orElseThrow().getCantidad()).isEqualTo(2);

        mockMvc.perform(post("/albumes/{albumId}/laminas/{laminaId}/cantidad", album.getId(), lamina.getId())
                        .param("delta", "-99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeError"));

        assertThat(laminaRepository.findById(lamina.getId()).orElseThrow().getCantidad()).isEqualTo(2);
    }

    @Test
    void cargaMasivaLoteExitoYRollbackAnteError() throws Exception {
        mockMvc.perform(get("/albumes/{albumId}/laminas/lote", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/lote"));

        String textoValido = """
                ARG-10;Lionel Messi;DORADA;3;Argentina;10
                CHI-01;Escudo Chile;HOLOGRAFICA;0;Chile;1
                """;

        mockMvc.perform(post("/albumes/{albumId}/laminas/lote", album.getId())
                        .param("modo", "CREAR_O_SUMAR")
                        .param("lineasTexto", textoValido))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(laminaRepository.countByAlbumId(album.getId())).isEqualTo(2);

        String textoConDuplicado = """
                ESP-16;Lamine Yamal;ESPECIAL;1;Espana;16
                ESP-16;Lamine Yamal Repetido;ESPECIAL;2;Espana;16
                """;

        mockMvc.perform(post("/albumes/{albumId}/laminas/lote", album.getId())
                        .param("modo", "CREAR_O_SUMAR")
                        .param("lineasTexto", textoConDuplicado))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/lote"))
                .andExpect(model().attributeExists("errorGlobal"));

        assertThat(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(album.getId(), "ESP-16")).isFalse();
    }

    @Test
    void vistasFaltantesYRepetidasGlobalesYPorAlbum() throws Exception {
        crearLamina("CHI-01", "Escudo Chile", TipoLamina.HOLOGRAFICA, 0);
        crearLamina("ARG-10", "Lionel Messi", TipoLamina.DORADA, 3);

        mockMvc.perform(get("/faltantes"))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/faltantes"))
                .andExpect(model().attribute("seccionActiva", "faltantes"))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(containsString("CHI-01")));

        mockMvc.perform(get("/albumes/{albumId}/faltantes", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/faltantes"))
                .andExpect(model().attribute("seccionActiva", "faltantes"))
                .andExpect(content().string(containsString("CHI-01")));

        mockMvc.perform(get("/repetidas"))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/repetidas"))
                .andExpect(model().attribute("seccionActiva", "repetidas"))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(containsString("ARG-10")));

        mockMvc.perform(get("/albumes/{albumId}/repetidas", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/repetidas"))
                .andExpect(model().attribute("seccionActiva", "repetidas"))
                .andExpect(content().string(containsString("ARG-10")));
    }

    @Test
    void eliminarLaminaConConfirmacion() throws Exception {
        Lamina lamina = crearLamina("FRA-07", "Kylian Mbappe", TipoLamina.LIMITADA, 1);

        mockMvc.perform(get("/albumes/{albumId}/laminas/{laminaId}/eliminar", album.getId(), lamina.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("laminas/eliminar"));

        mockMvc.perform(post("/albumes/{albumId}/laminas/{laminaId}/eliminar", album.getId(), lamina.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(laminaRepository.existsById(lamina.getId())).isFalse();
    }

    private Lamina crearLamina(String codigo, String nombre, TipoLamina tipo, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipo);
        lamina.setCantidad(cantidad);
        return laminaRepository.save(lamina);
    }
}
