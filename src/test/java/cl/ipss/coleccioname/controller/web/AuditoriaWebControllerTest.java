package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.AuditoriaEventoRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import cl.ipss.coleccioname.service.AlbumService;
import cl.ipss.coleccioname.service.LaminaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlbumService albumService;

    @Autowired
    private LaminaService laminaService;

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
    void listarYFiltrarBitacoraDeAuditoria() throws Exception {
        AlbumRequest albumReq = new AlbumRequest();
        albumReq.setNombre("Album Auditoria Web");
        albumReq.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        albumReq.setTipoLaminas("Comunes y Especiales");
        AlbumResponse album = albumService.crear(albumReq, "WEB");

        LaminaRequest laminaReq = new LaminaRequest();
        laminaReq.setCodigo("AUD-01");
        laminaReq.setNombre("Lamina Auditada");
        laminaReq.setTipoLamina(TipoLamina.COMUN);
        laminaReq.setCantidad(1);
        laminaService.crear(album.getId(), laminaReq, "API");

        mockMvc.perform(get("/auditoria"))
                .andExpect(status().isOk())
                .andExpect(view().name("auditoria/lista"))
                .andExpect(model().attribute("seccionActiva", "auditoria"))
                .andExpect(model().attribute("eventos", hasSize(2)))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(containsString("Album Auditoria Web")))
                .andExpect(content().string(containsString("AUD-01")));

        mockMvc.perform(get("/auditoria")
                        .param("entidad", "Album")
                        .param("accion", "CREAR")
                        .param("albumId", String.valueOf(album.getId())))
                .andExpect(status().isOk())
                .andExpect(view().name("auditoria/lista"))
                .andExpect(model().attribute("eventos", hasSize(1)));
    }
}
