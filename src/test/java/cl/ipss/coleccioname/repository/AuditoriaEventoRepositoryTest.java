package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.audit.AuditorAwareImpl;
import cl.ipss.coleccioname.config.JpaAuditingConfig;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.AuditoriaEvento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas de persistencia y consulta cronologica para {@link AuditoriaEventoRepository}.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, AuditorAwareImpl.class})
class AuditoriaEventoRepositoryTest {

    @Autowired
    private AuditoriaEventoRepository auditoriaEventoRepository;

    @Test
    void debePersistirYFiltrarEventosOrdenadosDescendentemente() {
        AuditoriaEvento ev1 = crearEvento(AccionAuditoria.CREAR, "Album", 1L, 1L,
                LocalDateTime.of(2026, 12, 18, 10, 0), "Album creado");
        AuditoriaEvento ev2 = crearEvento(AccionAuditoria.CARGA_MASIVA, "Lamina", null, 1L,
                LocalDateTime.of(2026, 12, 18, 10, 5), "Lote de 10 laminas");
        AuditoriaEvento ev3 = crearEvento(AccionAuditoria.CREAR, "Album", 2L, 2L,
                LocalDateTime.of(2026, 12, 18, 10, 10), "Segundo album");

        auditoriaEventoRepository.saveAllAndFlush(List.of(ev1, ev2, ev3));

        List<AuditoriaEvento> todos = auditoriaEventoRepository.findAllByOrderByFechaHoraDescIdDesc();
        assertThat(todos).extracting(AuditoriaEvento::getId)
                .containsExactly(ev3.getId(), ev2.getId(), ev1.getId());

        List<AuditoriaEvento> porEntidad = auditoriaEventoRepository.buscarConFiltros("Album", null, null);
        assertThat(porEntidad).extracting(AuditoriaEvento::getId)
                .containsExactly(ev3.getId(), ev1.getId());

        List<AuditoriaEvento> porAccionYAlbum = auditoriaEventoRepository.buscarConFiltros(
                "Lamina", AccionAuditoria.CARGA_MASIVA, 1L);
        assertThat(porAccionYAlbum).hasSize(1);
        assertThat(porAccionYAlbum.get(0).getEntidadId()).isNull();
    }

    private AuditoriaEvento crearEvento(AccionAuditoria accion, String entidad, Long entidadId,
                                        Long albumId, LocalDateTime fechaHora, String detalleNuevo) {
        AuditoriaEvento evento = new AuditoriaEvento();
        evento.setAccion(accion);
        evento.setEntidad(entidad);
        evento.setEntidadId(entidadId);
        evento.setAlbumId(albumId);
        evento.setUsuarioResponsable("coleccionista");
        evento.setOrigen("API");
        evento.setFechaHora(fechaHora);
        evento.setDetalleNuevo(detalleNuevo);
        return evento;
    }
}
