package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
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
import static org.hamcrest.Matchers.nullValue;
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
class LaminaApiControllerTest {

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

    private Album albumPrincipal;

    @BeforeEach
    void prepararDatos() {
        auditoriaEventoRepository.deleteAll();
        laminaRepository.deleteAll();
        albumRepository.deleteAll();

        Album album = new Album();
        album.setNombre("Mundial 2026");
        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        album.setTipoLaminas("Comunes, Especiales, Holográficas y Doradas");
        albumPrincipal = albumRepository.save(album);
    }

    @Test
    void crudCompletoYFiltrosDeLaminaPorAlbum() throws Exception {
        LaminaRequest req = new LaminaRequest();
        req.setCodigo("  arg-10 ");
        req.setNumeroOrden(10);
        req.setNombre("Lionel Messi");
        req.setTipoLamina(TipoLamina.DORADA);
        req.setSeccion("Argentina");
        req.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        req.setCantidad(3);

        MvcResult creado = mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/albumes/" + albumPrincipal.getId() + "/laminas/")))
                .andExpect(jsonPath("$.codigo").value("ARG-10"))
                .andExpect(jsonPath("$.estado").value("REPETIDA"))
                .andExpect(jsonPath("$.cantidadRepetidas").value(2))
                .andReturn();

        Long laminaId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/albumes/{albumId}/laminas", albumPrincipal.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .param("estado", "REPETIDA")
                        .param("tipo", "DORADA")
                        .param("seccion", "Arg")
                        .param("q", "Messi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(laminaId));

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{laminaId}", albumPrincipal.getId(), laminaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lionel Messi"));

        req.setNombre("Lionel Messi (Capitán)");
        req.setCantidad(1);
        mockMvc.perform(put("/api/albumes/{albumId}/laminas/{laminaId}", albumPrincipal.getId(), laminaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lionel Messi (Capitán)"))
                .andExpect(jsonPath("$.estado").value("TENIDA"));

        mockMvc.perform(delete("/api/albumes/{albumId}/laminas/{laminaId}", albumPrincipal.getId(), laminaId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{laminaId}", albumPrincipal.getId(), laminaId))
                .andExpect(status().isNotFound());
    }

    @Test
    void codigoDuplicadoMismoAlbum409YEnOtroAlbum201() throws Exception {
        LaminaRequest req = new LaminaRequest();
        req.setCodigo("CHI-01");
        req.setNombre("Escudo Chile");
        req.setTipoLamina(TipoLamina.HOLOGRAFICA);
        req.setCantidad(0);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        Album otro = new Album();
        otro.setNombre("Copa America 2026");
        otro.setFechaLanzamiento(LocalDate.of(2026, 1, 1));
        otro.setTipoLaminas("Comunes");
        otro = albumRepository.save(otro);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", otro.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    @Test
    void laminaDeOtroAlbumRetorna404() throws Exception {
        Album otro = new Album();
        otro.setNombre("Otro Album");
        otro.setFechaLanzamiento(LocalDate.of(2026, 1, 1));
        otro.setTipoLaminas("Comunes");
        otro = albumRepository.save(otro);

        Lamina laminaOtro = new Lamina();
        laminaOtro.setAlbum(otro);
        laminaOtro.setCodigo("BRA-09");
        laminaOtro.setNombre("Jugador Brasil");
        laminaOtro.setTipoLamina(TipoLamina.COMUN);
        laminaOtro.setCantidad(1);
        laminaOtro = laminaRepository.save(laminaOtro);

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{laminaId}", albumPrincipal.getId(), laminaOtro.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void fechaAnteriorAlAlbumYLetrasEnCampoNumericoRetornan400EnEspanol() throws Exception {
        LaminaRequest fechaInvalida = new LaminaRequest();
        fechaInvalida.setCodigo("ESP-01");
        fechaInvalida.setNombre("Escudo España");
        fechaInvalida.setTipoLamina(TipoLamina.ESPECIAL);
        fechaInvalida.setFechaLanzamiento(LocalDate.of(2026, 1, 1));
        fechaInvalida.setCantidad(1);

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fechaInvalida)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erroresPorCampo.fechaLanzamiento", notNullValue()));

        String jsonConLetras = """
                {
                  "codigo": "ARG-01",
                  "nombre": "Escudo Argentina",
                  "tipoLamina": "COMUN",
                  "cantidad": "abc"
                }
                """;

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumPrincipal.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConLetras))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresPorCampo.cantidad", containsString("número entero")));
    }

    @Test
    void subirValidarYBorrarFotoDeLamina() throws Exception {
        Lamina lamina = new Lamina();
        lamina.setAlbum(albumPrincipal);
        lamina.setCodigo("CHI-07");
        lamina.setNombre("Alexis Sánchez");
        lamina.setTipoLamina(TipoLamina.ESPECIAL);
        lamina.setCantidad(1);
        lamina = laminaRepository.save(lamina);

        MockMultipartFile png = new MockMultipartFile("archivo", "alexis.png", "image/png", new byte[]{10, 20, 30});
        MvcResult subida = mockMvc.perform(multipart("/api/albumes/{albumId}/laminas/{laminaId}/foto",
                        albumPrincipal.getId(), lamina.getId())
                        .file(png))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl", startsWith("/uploads/laminas/")))
                .andReturn();

        String imagenUrl = objectMapper.readTree(subida.getResponse().getContentAsString()).get("imagenUrl").asText();
        mockMvc.perform(get(imagenUrl))
                .andExpect(status().isOk());

        MockMultipartFile txt = new MockMultipartFile("archivo", "notas.txt", "text/plain", "hola".getBytes());
        mockMvc.perform(multipart("/api/albumes/{albumId}/laminas/{laminaId}/foto",
                        albumPrincipal.getId(), lamina.getId())
                        .file(txt))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        MockMultipartFile vacio = new MockMultipartFile("archivo", "vacio.png", "image/png", new byte[0]);
        mockMvc.perform(multipart("/api/albumes/{albumId}/laminas/{laminaId}/foto",
                        albumPrincipal.getId(), lamina.getId())
                        .file(vacio))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(delete("/api/albumes/{albumId}/laminas/{laminaId}/foto",
                        albumPrincipal.getId(), lamina.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl").value(nullValue()));
    }
}
