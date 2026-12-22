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
import static org.hamcrest.Matchers.hasSize;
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
class AlbumWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private AuditoriaEventoRepository auditoriaEventoRepository;

    @BeforeEach
    void limpiarBase() {
        auditoriaEventoRepository.deleteAll();
        laminaRepository.deleteAll();
        albumRepository.deleteAll();
    }

    @Test
    void raizRedirigeAListaDeAlbumes() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes"));
    }

    @Test
    void listarAlbumesConYSinFiltro() throws Exception {
        crearAlbum("Mundial 2026", LocalDate.of(2026, 3, 15));
        crearAlbum("Campeonato Nacional 2026", LocalDate.of(2026, 2, 1));

        mockMvc.perform(get("/albumes"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/lista"))
                .andExpect(model().attribute("seccionActiva", "albumes"))
                .andExpect(model().attribute("albumes", hasSize(2)))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(containsString("Mundial 2026")))
                .andExpect(content().string(containsString("Campeonato Nacional 2026")));

        mockMvc.perform(get("/albumes").param("nombre", "mundial"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/lista"))
                .andExpect(model().attribute("albumes", hasSize(1)));
    }

    @Test
    void mostrarFormularioNuevoYCrearAlbumValidoConPRGYAuditoriaWeb() throws Exception {
        mockMvc.perform(get("/albumes/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/formulario"));

        mockMvc.perform(post("/albumes")
                        .param("nombre", "Copa America 2026")
                        .param("editorial", "Panini")
                        .param("descripcion", "Edicion coleccionista")
                        .param("fechaLanzamiento", "2026-04-01")
                        .param("tipoLaminas", "Comunes y Especiales"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes"))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(albumRepository.existsByNombreIgnoreCase("Copa America 2026")).isTrue();
        assertThat(auditoriaEventoRepository.findAllByOrderByFechaHoraDescIdDesc())
                .anyMatch(e -> "WEB".equals(e.getOrigen()) && "Album".equals(e.getEntidad()));
    }

    @Test
    void crearAlbumMultipartConPortadaSubeImagen() throws Exception {
        MockMultipartFile portada = new MockMultipartFile(
                "portada",
                "portada.png",
                "image/png",
                new byte[]{1, 2, 3, 4}
        );

        mockMvc.perform(multipart("/albumes")
                        .file(portada)
                        .param("nombre", "Album Con Portada")
                        .param("fechaLanzamiento", "2026-05-01")
                        .param("tipoLaminas", "Comunes y Holograficas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes"));

        Album guardado = albumRepository.findByNombreIgnoreCase("Album Con Portada").orElseThrow();
        assertThat(guardado.getImagenUrl()).startsWith("/uploads/albumes/");
    }

    @Test
    void crearAlbumInvalidoRetornaFormularioConservandoDatos() throws Exception {
        mockMvc.perform(post("/albumes")
                        .param("nombre", "")
                        .param("editorial", "Salo")
                        .param("fechaLanzamiento", "2026-05-01")
                        .param("tipoLaminas", "Comunes"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/formulario"))
                .andExpect(model().attributeHasFieldErrors("albumRequest", "nombre"))
                .andExpect(content().string(containsString("Salo")));
    }

    @Test
    void crearAlbumNombreDuplicadoRetornaFormularioConErrorGlobal() throws Exception {
        crearAlbum("Mundial 2026", LocalDate.of(2026, 3, 15));

        mockMvc.perform(post("/albumes")
                        .param("nombre", "mundial 2026")
                        .param("fechaLanzamiento", "2026-03-15")
                        .param("tipoLaminas", "Comunes y Especiales"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/formulario"))
                .andExpect(model().attributeExists("errorGlobal"));
    }

    @Test
    void verDetalleConFiltrosYEditarAlbum() throws Exception {
        Album album = crearAlbum("Mundial 2026", LocalDate.of(2026, 3, 15));
        crearLamina(album, "ARG-10", "Lionel Messi", TipoLamina.DORADA, "Argentina", 3);
        crearLamina(album, "CHI-01", "Escudo Chile", TipoLamina.HOLOGRAFICA, "Chile", 0);

        mockMvc.perform(get("/albumes/{id}", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/detalle"))
                .andExpect(model().attributeExists("album"))
                .andExpect(model().attribute("laminas", hasSize(2)))
                .andExpect(model().attribute("secciones", hasSize(2)))
                .andExpect(content().string(containsString("<select id=\"filtro-seccion\"")))
                .andExpect(content().string(containsString(">Argentina</option>")))
                .andExpect(content().string(containsString(">Chile</option>")));

        mockMvc.perform(get("/albumes/{id}", album.getId())
                        .param("estado", "FALTANTE")
                        .param("tipo", "HOLOGRAFICA")
                        .param("q", "CHI"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/detalle"))
                .andExpect(model().attribute("laminas", hasSize(1)));

        mockMvc.perform(get("/albumes/{id}", album.getId())
                        .param("q", "Chile"))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/detalle"))
                .andExpect(model().attribute("laminas", hasSize(1)));

        mockMvc.perform(get("/albumes/{id}/editar", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/formulario"));

        mockMvc.perform(post("/albumes/{id}", album.getId())
                        .param("nombre", "Mundial 2026 Actualizado")
                        .param("editorial", "Panini Chile")
                        .param("fechaLanzamiento", "2026-03-15")
                        .param("tipoLaminas", "Comunes y Doradas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes/" + album.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        Album actualizado = albumRepository.findById(album.getId()).orElseThrow();
        assertThat(actualizado.getNombre()).isEqualTo("Mundial 2026 Actualizado");
        assertThat(actualizado.getEditorial()).isEqualTo("Panini Chile");
    }

    @Test
    void eliminarAlbumConLaminasPideConfirmacionYLuegoEliminaForzado() throws Exception {
        Album album = crearAlbum("Album Con Laminas", LocalDate.of(2026, 3, 15));
        crearLamina(album, "ARG-10", "Lionel Messi", TipoLamina.DORADA, "Argentina", 1);

        mockMvc.perform(get("/albumes/{id}/eliminar", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/eliminar"));

        mockMvc.perform(post("/albumes/{id}/eliminar", album.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("albumes/eliminar"))
                .andExpect(model().attributeExists("errorGlobal"))
                .andExpect(model().attribute("requiereForzar", true));

        assertThat(albumRepository.existsById(album.getId())).isTrue();

        mockMvc.perform(post("/albumes/{id}/eliminar", album.getId())
                        .param("forzar", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/albumes"))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(albumRepository.existsById(album.getId())).isFalse();
    }

    @Test
    void albumInexistenteYParametroInvalidoMuestranVistasDeError() throws Exception {
        mockMvc.perform(get("/albumes/99999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));

        mockMvc.perform(get("/albumes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
    }

    private Album crearAlbum(String nombre, LocalDate fecha) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setFechaLanzamiento(fecha);
        album.setTipoLaminas("Comunes y Especiales");
        return albumRepository.save(album);
    }

    private Lamina crearLamina(Album album, String codigo, String nombre, TipoLamina tipo, String seccion, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipo);
        lamina.setSeccion(seccion);
        lamina.setCantidad(cantidad);
        return laminaRepository.save(lamina);
    }
}
