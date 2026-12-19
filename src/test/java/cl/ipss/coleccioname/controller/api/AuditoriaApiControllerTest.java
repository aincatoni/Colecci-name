package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.AjusteCantidadRequest;
import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaApiControllerTest {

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
    void consultarAuditoriaTrasMutacionesYFiltros() throws Exception {
        AlbumRequest albumReq = new AlbumRequest();
        albumReq.setNombre("Album Auditado");
        albumReq.setFechaLanzamiento(LocalDate.of(2026, 3, 1));
        albumReq.setTipoLaminas("Comunes");

        MvcResult albumRes = mockMvc.perform(post("/api/albumes")
                        .header("X-Usuario", "ain.cortes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(albumReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long albumId = objectMapper.readTree(albumRes.getResponse().getContentAsString()).get("id").asLong();

        LaminaRequest laminaReq = new LaminaRequest();
        laminaReq.setCodigo("CHI-10");
        laminaReq.setNombre("Jugador 10");
        laminaReq.setTipoLamina(TipoLamina.ESPECIAL);
        laminaReq.setCantidad(1);

        MvcResult laminaRes = mockMvc.perform(post("/api/albumes/{albumId}/laminas", albumId)
                        .header("X-Usuario", "ain.cortes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(laminaReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long laminaId = objectMapper.readTree(laminaRes.getResponse().getContentAsString()).get("id").asLong();

        AjusteCantidadRequest ajuste = new AjusteCantidadRequest();
        ajuste.setDelta(1);
        mockMvc.perform(patch("/api/albumes/{albumId}/laminas/{laminaId}/cantidad", albumId, laminaId)
                        .header("X-Usuario", "ain.cortes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ajuste)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auditoria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].accion").value("ACTUALIZAR_CANTIDAD"))
                .andExpect(jsonPath("$[0].origen").value("API"))
                .andExpect(jsonPath("$[0].usuarioResponsable").value("ain.cortes"));

        mockMvc.perform(get("/api/auditoria").param("entidad", "Album"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].accion").value("CREAR"));

        mockMvc.perform(get("/api/auditoria").param("accion", "ACTUALIZAR_CANTIDAD").param("albumId", albumId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].entidadId").value(laminaId));
    }

    @Test
    void filtrosInvalidosEnAuditoriaRetornan400() throws Exception {
        mockMvc.perform(get("/api/auditoria").param("accion", "NO_EXISTE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresPorCampo.accion", notNullValue()));

        mockMvc.perform(get("/api/auditoria").param("albumId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresPorCampo.albumId", containsString("número entero")));
    }
}
