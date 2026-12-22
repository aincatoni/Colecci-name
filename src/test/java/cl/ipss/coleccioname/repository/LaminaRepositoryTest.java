package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.audit.AuditorAwareImpl;
import cl.ipss.coleccioname.config.JpaAuditingConfig;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas de persistencia, restricciones y consultas derivadas/filtradas para {@link LaminaRepository}.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, AuditorAwareImpl.class})
class LaminaRepositoryTest {

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void debePersistirLaminaConAuditableYMetodosDerivadosDeEstado() {
        Album album = albumRepository.saveAndFlush(crearAlbum("Album Estados"));

        Lamina faltante = laminaRepository.saveAndFlush(crearLamina(album, "F-01", 1, "Faltante", TipoLamina.COMUN, "Chile", 0));
        Lamina tenida = laminaRepository.saveAndFlush(crearLamina(album, "T-01", 2, "Tenida", TipoLamina.ESPECIAL, "Chile", 1));
        Lamina repetida = laminaRepository.saveAndFlush(crearLamina(album, "R-01", 3, "Repetida", TipoLamina.DORADA, "Argentina", 3));

        assertThat(faltante.getId()).isNotNull();
        assertThat(faltante.getVersion()).isEqualTo(0L);
        assertThat(faltante.getCreadoEn()).isNotNull();
        assertThat(faltante.getActualizadoEn()).isNotNull();
        assertThat(faltante.getCreadoPor()).isEqualTo("coleccionista");
        assertThat(faltante.getAlbum().getId()).isEqualTo(album.getId());

        assertThat(faltante.getEstado()).isEqualTo(EstadoLamina.FALTANTE);
        assertThat(faltante.getCantidadRepetidas()).isZero();

        assertThat(tenida.getEstado()).isEqualTo(EstadoLamina.TENIDA);
        assertThat(tenida.getCantidadRepetidas()).isZero();

        assertThat(repetida.getEstado()).isEqualTo(EstadoLamina.REPETIDA);
        assertThat(repetida.getCantidadRepetidas()).isEqualTo(2);
    }

    @Test
    void debeImpedirCodigoDuplicadoEnMismoAlbumYPermitirloEnDistintoAlbum() {
        Album album1 = albumRepository.saveAndFlush(crearAlbum("Album Uno"));
        Album album2 = albumRepository.saveAndFlush(crearAlbum("Album Dos"));

        laminaRepository.saveAndFlush(crearLamina(album1, "ARG-10", 10, "Messi", TipoLamina.DORADA, "Argentina", 1));
        Lamina enOtroAlbum = laminaRepository.saveAndFlush(crearLamina(album2, "ARG-10", 10, "Messi Otro", TipoLamina.COMUN, "Argentina", 2));
        assertThat(enOtroAlbum.getId()).isNotNull();

        Lamina duplicadaEnAlbum1 = crearLamina(album1, "ARG-10", 11, "Messi Duplicado", TipoLamina.COMUN, "Argentina", 0);
        assertThatThrownBy(() -> laminaRepository.saveAndFlush(duplicadaEnAlbum1))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void debeConsultarDerivadasDeFaltantesRepetidasYBorradoPorAlbum() {
        Album album1 = albumRepository.saveAndFlush(crearAlbum("Album Derivadas 1"));
        Album album2 = albumRepository.saveAndFlush(crearAlbum("Album Derivadas 2"));

        Lamina l1 = laminaRepository.saveAndFlush(crearLamina(album1, "A-01", 1, "Uno", TipoLamina.COMUN, "Sec A", 0));
        Lamina l2 = laminaRepository.saveAndFlush(crearLamina(album1, "A-02", 2, "Dos", TipoLamina.ESPECIAL, "Sec A", 1));
        Lamina l3 = laminaRepository.saveAndFlush(crearLamina(album1, "A-03", 3, "Tres", TipoLamina.HOLOGRAFICA, "Sec B", 4));
        laminaRepository.saveAndFlush(crearLamina(album2, "B-01", 1, "Otro Album", TipoLamina.COMUN, "Sec X", 0));

        assertThat(laminaRepository.findByAlbumIdOrderByIdAsc(album1.getId())).hasSize(3);
        assertThat(laminaRepository.findByIdAndAlbumId(l2.getId(), album1.getId())).isPresent();
        assertThat(laminaRepository.findByIdAndAlbumId(l2.getId(), album2.getId())).isEmpty();
        assertThat(laminaRepository.findByAlbumIdAndCodigoIgnoreCase(album1.getId(), "a-01")).isPresent();
        assertThat(laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(album1.getId(), "a-02")).isTrue();
        assertThat(laminaRepository.existsByAlbumIdAndCodigoIgnoreCaseAndIdNot(album1.getId(), "a-02", l2.getId())).isFalse();
        assertThat(laminaRepository.existsByAlbumIdAndCodigoIgnoreCaseAndIdNot(album1.getId(), "a-02", l1.getId())).isTrue();
        assertThat(laminaRepository.countByAlbumId(album1.getId())).isEqualTo(3L);

        List<Lamina> faltantes = laminaRepository.findByAlbumIdAndCantidadOrderByIdAsc(album1.getId(), 0);
        assertThat(faltantes).extracting(Lamina::getId).containsExactly(l1.getId());

        List<Lamina> repetidas = laminaRepository.findByAlbumIdAndCantidadGreaterThanOrderByIdAsc(album1.getId(), 1);
        assertThat(repetidas).extracting(Lamina::getId).containsExactly(l3.getId());

        laminaRepository.deleteByAlbumId(album1.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(laminaRepository.countByAlbumId(album1.getId())).isZero();
        assertThat(laminaRepository.countByAlbumId(album2.getId())).isEqualTo(1L);
    }

    @Test
    void debeConsultarFaltantesYRepetidasGlobalesConAlbumCargado() {
        Album album1 = albumRepository.saveAndFlush(crearAlbum("Global 1"));
        Album album2 = albumRepository.saveAndFlush(crearAlbum("Global 2"));

        laminaRepository.saveAndFlush(crearLamina(album1, "G-01", 1, "Falta 1", TipoLamina.COMUN, "S1", 0));
        laminaRepository.saveAndFlush(crearLamina(album2, "G-02", 2, "Rep 2", TipoLamina.DORADA, "S2", 2));

        entityManager.flush();
        entityManager.clear();

        List<Lamina> faltantes = laminaRepository.findByCantidadOrderByAlbumIdAscIdAsc(0);
        assertThat(faltantes).hasSize(1);
        assertThat(faltantes.get(0).getAlbum().getNombre()).isEqualTo("Global 1");

        List<Lamina> repetidas = laminaRepository.findByCantidadGreaterThanOrderByAlbumIdAscIdAsc(1);
        assertThat(repetidas).hasSize(1);
        assertThat(repetidas.get(0).getAlbum().getNombre()).isEqualTo("Global 2");
    }

    @Test
    void debeAplicarFiltrosCombinadosPorEstadoTipoSeccionYTexto() {
        Album album = albumRepository.saveAndFlush(crearAlbum("Album Filtros"));

        laminaRepository.saveAndFlush(crearLamina(album, "ARG-10", 10, "Lionel Messi", TipoLamina.DORADA, "Seleccion Argentina", 3));
        laminaRepository.saveAndFlush(crearLamina(album, "CHI-01", 1, "Escudo Chile", TipoLamina.HOLOGRAFICA, "Seleccion Chile", 0));
        laminaRepository.saveAndFlush(crearLamina(album, "CHI-07", null, "Alexis Sanchez", TipoLamina.COMUN, "Seleccion Chile", 1));
        laminaRepository.saveAndFlush(crearLamina(album, "SIN-01", 99, "Sin Seccion", TipoLamina.COMUN, "   ", 1));

        assertThat(laminaRepository.buscarConFiltros(album.getId(), null, null, null, null)).hasSize(4);
        assertThat(laminaRepository.buscarConFiltros(album.getId(), EstadoLamina.FALTANTE, null, null, null))
                .extracting(Lamina::getCodigo).containsExactly("CHI-01");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), EstadoLamina.TENIDA, null, null, null))
                .extracting(Lamina::getCodigo).containsExactly("SIN-01", "CHI-07");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), EstadoLamina.REPETIDA, null, null, null))
                .extracting(Lamina::getCodigo).containsExactly("ARG-10");

        assertThat(laminaRepository.buscarConFiltros(album.getId(), null, TipoLamina.HOLOGRAFICA, null, null))
                .extracting(Lamina::getCodigo).containsExactly("CHI-01");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), null, null, "chile", null))
                .extracting(Lamina::getCodigo).containsExactly("CHI-01", "CHI-07");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), null, null, null, "messi"))
                .extracting(Lamina::getCodigo).containsExactly("ARG-10");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), null, null, null, "argentina"))
                .extracting(Lamina::getCodigo).containsExactly("ARG-10");
        assertThat(laminaRepository.buscarConFiltros(album.getId(), EstadoLamina.TENIDA, TipoLamina.COMUN, "CHILE", "chi-07"))
                .extracting(Lamina::getCodigo).containsExactly("CHI-07");

        assertThat(laminaRepository.findSeccionesDistintasPorAlbum(album.getId()))
                .containsExactly("Seleccion Argentina", "Seleccion Chile");
    }

    private Album crearAlbum(String nombre) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setEditorial("Panini");
        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        album.setTipoLaminas("Comunes y Especiales");
        return album;
    }

    private Lamina crearLamina(Album album, String codigo, Integer numeroOrden, String nombre,
                               TipoLamina tipo, String seccion, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNumeroOrden(numeroOrden);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipo);
        lamina.setSeccion(seccion);
        lamina.setCantidad(cantidad);
        return lamina;
    }
}
