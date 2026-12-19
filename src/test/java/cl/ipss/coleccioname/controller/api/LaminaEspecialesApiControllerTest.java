package cl.ipss.coleccioname.controller.api;

import cl.ipss.coleccioname.dto.request.AjusteCantidadRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteItemRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteRequest;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.ModoCargaLote;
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

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LaminaEspecialesApiControllerTest {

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

    private Album album1;
    private Album album2;

    @BeforeEach
    void prepararDatos() {
        auditoriaEventoRepository.deleteAll();
        laminaRepository.deleteAll();
        albumRepository.deleteAll();

        Album a1 = new Album();
        a1.setNombre("Mundial 2026");
        a1.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        a1.setTipoLaminas("Comunes y Especiales");
        album1 = albumRepository.save(a1);

        Album a2 = new Album();
        a2.setNombre("Campeonato Nacional 2026");
        a2.setFechaLanzamiento(LocalDate.of(2026, 2, 1));
        a2.setTipoLaminas("Comunes");
        album2 = albumRepository.save(a2);
    }

    @Test
    void cargaMasivaCrearOSumarYReemplazarCantidad() throws Exception {
        LaminaLoteRequest lote = new LaminaLoteRequest();
        lote.setModo(ModoCargaLote.CREAR_O_SUMAR);
        lote.setLaminas(List.of(
                item("ARG-10", "Lionel Messi", TipoLamina.DORADA, 3),
                item("CHI-01", "Escudo Chile", TipoLamina.HOLOGRAFICA, 0)
        ));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lote)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProcesadas").value(2))
                .andExpect(jsonPath("$.creadas").value(2))
                .andExpect(jsonPath("$.actualizadas").value(0))
                .andExpect(jsonPath("$.laminas[0].estado").value("REPETIDA"));

        LaminaLoteRequest suma = new LaminaLoteRequest();
        suma.setModo(ModoCargaLote.CREAR_O_SUMAR);
        suma.setLaminas(List.of(item("ARG-10", "Lionel Messi", TipoLamina.DORADA, 2)));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(suma)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actualizadas").value(1))
                .andExpect(jsonPath("$.laminas[0].cantidad").value(5));

        LaminaLoteRequest reemplazo = new LaminaLoteRequest();
        reemplazo.setModo(ModoCargaLote.REEMPLAZAR_CANTIDAD);
        reemplazo.setLaminas(List.of(item("ARG-10", "Lionel Messi", TipoLamina.DORADA, 1)));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reemplazo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laminas[0].cantidad").value(1))
                .andExpect(jsonPath("$.laminas[0].estado").value("TENIDA"));
    }

    @Test
    void cargaMasivaEjecutaRollbackCompletoAnteSoloCrearExistenteODuplicadoEnPayload() throws Exception {
        Lamina existente = new Lamina();
        existente.setAlbum(album1);
        existente.setCodigo("ARG-10");
        existente.setNombre("Lionel Messi");
        existente.setTipoLamina(TipoLamina.DORADA);
        existente.setCantidad(1);
        laminaRepository.save(existente);

        LaminaLoteRequest soloCrear = new LaminaLoteRequest();
        soloCrear.setModo(ModoCargaLote.SOLO_CREAR);
        soloCrear.setLaminas(List.of(
                item("NUEVA-01", "Lamina Nueva", TipoLamina.COMUN, 1),
                item("ARG-10", "Lionel Messi", TipoLamina.DORADA, 2)
        ));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(soloCrear)))
                .andExpect(status().isConflict());

        assertThat(laminaRepository.countByAlbumId(album1.getId())).isEqualTo(1);

        LaminaLoteRequest duplicadosPayload = new LaminaLoteRequest();
        duplicadosPayload.setModo(ModoCargaLote.CREAR_O_SUMAR);
        duplicadosPayload.setLaminas(List.of(
                item("BRA-01", "Escudo Brasil", TipoLamina.COMUN, 1),
                item("bra-01", "Escudo Brasil", TipoLamina.COMUN, 1)
        ));

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicadosPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erroresPorCampo.laminas", notNullValue()));

        assertThat(laminaRepository.countByAlbumId(album1.getId())).isEqualTo(1);
    }

    @Test
    void ajustarCantidadDeltaYValidaciones() throws Exception {
        Lamina lamina = guardarLamina(album1, "URU-09", "Luis Suárez", TipoLamina.COMUN, 1);

        AjusteCantidadRequest inc = new AjusteCantidadRequest();
        inc.setDelta(1);
        mockMvc.perform(patch("/api/albumes/{albumId}/laminas/{laminaId}/cantidad", album1.getId(), lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(2))
                .andExpect(jsonPath("$.estado").value("REPETIDA"))
                .andExpect(jsonPath("$.cantidadRepetidas").value(1));

        AjusteCantidadRequest negativo = new AjusteCantidadRequest();
        negativo.setDelta(-99);
        mockMvc.perform(patch("/api/albumes/{albumId}/laminas/{laminaId}/cantidad", album1.getId(), lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negativo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erroresPorCampo.cantidad", notNullValue()));

        AjusteCantidadRequest absoluta = new AjusteCantidadRequest();
        absoluta.setCantidad(5);
        mockMvc.perform(patch("/api/albumes/{albumId}/laminas/{laminaId}/cantidad", album1.getId(), lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(absoluta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(5));

        AjusteCantidadRequest ambos = new AjusteCantidadRequest();
        ambos.setDelta(1);
        ambos.setCantidad(2);
        mockMvc.perform(patch("/api/albumes/{albumId}/laminas/{laminaId}/cantidad", album1.getId(), lamina.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ambos)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listadosFaltantesYRepetidasPorAlbumYGlobales() throws Exception {
        guardarLamina(album1, "A1-01", "Faltante 1", TipoLamina.COMUN, 0);
        guardarLamina(album1, "A1-02", "Tenida 1", TipoLamina.COMUN, 1);
        guardarLamina(album1, "A1-03", "Repetida 1", TipoLamina.DORADA, 3);
        guardarLamina(album2, "A2-01", "Faltante 2", TipoLamina.COMUN, 0);
        guardarLamina(album2, "A2-02", "Repetida 2", TipoLamina.ESPECIAL, 4);

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/faltantes", album1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFaltantes").value(1))
                .andExpect(jsonPath("$.laminas", hasSize(1)))
                .andExpect(jsonPath("$.laminas[0].codigo").value("A1-01"));

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/repetidas", album1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLaminasRepetidas").value(1))
                .andExpect(jsonPath("$.totalEjemplaresRepetidos").value(2))
                .andExpect(jsonPath("$.laminas[0].cantidadTotal").value(3))
                .andExpect(jsonPath("$.laminas[0].cantidadRepetidas").value(2));

        mockMvc.perform(get("/api/laminas/faltantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFaltantes").value(2))
                .andExpect(jsonPath("$.laminas", hasSize(2)));

        mockMvc.perform(get("/api/laminas/repetidas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLaminasRepetidas").value(2))
                .andExpect(jsonPath("$.totalEjemplaresRepetidos").value(5))
                .andExpect(jsonPath("$.laminas", hasSize(2)));
    }

    @Test
    void openApiDocsExponeEndpointsPrincipales() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/albumes")))
                .andExpect(content().string(containsString("/api/albumes/{albumId}/laminas/lote")))
                .andExpect(content().string(containsString("/api/auditoria")));
    }

    private LaminaLoteItemRequest item(String codigo, String nombre, TipoLamina tipo, int cantidad) {
        LaminaLoteItemRequest req = new LaminaLoteItemRequest();
        req.setCodigo(codigo);
        req.setNombre(nombre);
        req.setTipoLamina(tipo);
        req.setCantidad(cantidad);
        return req;
    }

    private Lamina guardarLamina(Album album, String codigo, String nombre, TipoLamina tipo, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipo);
        lamina.setCantidad(cantidad);
        return laminaRepository.save(lamina);
    }
}
