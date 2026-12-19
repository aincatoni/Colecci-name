package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AlbumApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void crearListarDetalleYActualizarAlbum() throws Exception {
        AlbumRequest req = new AlbumRequest();
        req.setNombre("Mundial 2026 — Edición Oficial");
        req.setEditorial("Panini");
        req.setDescripcion("Álbum oficial de selecciones");
        req.setImagenUrl("https://ejemplo.cl/portadas/mundial2026.png");
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        req.setTipoLaminas("Comunes, Especiales y Holográficas");

        MvcResult creadoResult = mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/albumes/")))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nombre").value("Mundial 2026 — Edición Oficial"))
                .andExpect(jsonPath("$.resumen.totalLaminas").value(0))
                .andReturn();

        Long albumId = objectMapper.readTree(creadoResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/albumes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(albumId));

        mockMvc.perform(get("/api/albumes").param("nombre", "mundial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/albumes/{albumId}", albumId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editorial").value("Panini"));

        req.setEditorial("Panini Chile");
        mockMvc.perform(put("/api/albumes/{albumId}", albumId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editorial").value("Panini Chile"));
    }

    @Test
    void obtenerAlbumInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/albumes/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/albumes/99999"))
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void crearAlbumDuplicadoInsensibleAMayusculasRetorna409() throws Exception {
        AlbumRequest req1 = new AlbumRequest();
        req1.setNombre("Campeonato Nacional 2026");
        req1.setFechaLanzamiento(LocalDate.of(2026, 2, 1));
        req1.setTipoLaminas("Comunes y Especiales");

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        AlbumRequest req2 = new AlbumRequest();
        req2.setNombre("  campeonato nacional 2026  ");
        req2.setFechaLanzamiento(LocalDate.of(2026, 2, 1));
        req2.setTipoLaminas("Comunes y Especiales");

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void crearAlbumInvalidoYPathNoNumericoRetornan400EnEspanol() throws Exception {
        AlbumRequest invalido = new AlbumRequest();
        invalido.setNombre("");
        invalido.setTipoLaminas("Comunes");

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresPorCampo.nombre", notNullValue()))
                .andExpect(jsonPath("$.erroresPorCampo.fechaLanzamiento", notNullValue()));

        mockMvc.perform(get("/api/albumes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresPorCampo.albumId", containsString("número entero")));
    }

    @Test
    void subirPortadaYServirArchivoPorUploads() throws Exception {
        Album album = crearAlbumEnBd("Album Portada", LocalDate.of(2026, 1, 10));
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "portada.png",
                "image/png",
                new byte[]{1, 2, 3, 4}
        );

        MvcResult result = mockMvc.perform(multipart("/api/albumes/{albumId}/imagen", album.getId())
                        .file(archivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl", startsWith("/uploads/albumes/")))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String imagenUrl = json.get("imagenUrl").asText();

        mockMvc.perform(get(imagenUrl))
                .andExpect(status().isOk());
    }

    @Test
    void eliminarAlbumConLaminasProtegido409YLuegoForzado204() throws Exception {
        Album album = crearAlbumEnBd("Album Protegido", LocalDate.of(2026, 1, 10));
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo("ARG-10");
        lamina.setNombre("Lionel Messi");
        lamina.setTipoLamina(TipoLamina.DORADA);
        lamina.setCantidad(1);
        laminaRepository.save(lamina);

        mockMvc.perform(delete("/api/albumes/{albumId}", album.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("forzar=true")));

        mockMvc.perform(delete("/api/albumes/{albumId}", album.getId())
                        .param("forzar", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/albumes/{albumId}", album.getId()))
                .andExpect(status().isNotFound());
    }

    private Album crearAlbumEnBd(String nombre, LocalDate fecha) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setFechaLanzamiento(fecha);
        album.setTipoLaminas("Comunes y Especiales");
        return albumRepository.save(album);
    }
}
