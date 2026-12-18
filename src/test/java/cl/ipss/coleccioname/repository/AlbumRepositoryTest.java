package cl.ipss.coleccioname.repository;

import cl.ipss.coleccioname.audit.AuditorAwareImpl;
import cl.ipss.coleccioname.config.JpaAuditingConfig;
import cl.ipss.coleccioname.model.Album;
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
 * Pruebas de persistencia y consultas para {@link AlbumRepository}.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, AuditorAwareImpl.class})
class AlbumRepositoryTest {

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void debePersistirAlbumConCamposAuditableYVersion() {
        Album album = crearAlbum("Mundial 2026 - Edicion Oficial", "Panini");

        Album guardado = albumRepository.saveAndFlush(album);

        assertThat(guardado.getId()).isNotNull();
        assertThat(guardado.getVersion()).isEqualTo(0L);
        assertThat(guardado.getCreadoEn()).isNotNull();
        assertThat(guardado.getActualizadoEn()).isNotNull();
        assertThat(guardado.getCreadoPor()).isEqualTo("coleccionista");
        assertThat(guardado.getActualizadoPor()).isEqualTo("coleccionista");
    }

    @Test
    void debeRechazarNombreDuplicadoPorRestriccionUnica() {
        albumRepository.saveAndFlush(crearAlbum("Campeonato Nacional 2026", "Salo"));

        Album duplicado = crearAlbum("Campeonato Nacional 2026", "Panini");

        assertThatThrownBy(() -> albumRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void debeConsultarExistenciaYBusquedaInsensibleAMayusculas() {
        Album a1 = albumRepository.saveAndFlush(crearAlbum("Mundial 2026", "Panini"));
        Album a2 = albumRepository.saveAndFlush(crearAlbum("Copa America 2024", "Panini"));

        assertThat(albumRepository.existsByNombreIgnoreCase("mundial 2026")).isTrue();
        assertThat(albumRepository.existsByNombreIgnoreCaseAndIdNot("mundial 2026", a1.getId())).isFalse();
        assertThat(albumRepository.existsByNombreIgnoreCaseAndIdNot("mundial 2026", a2.getId())).isTrue();
        assertThat(albumRepository.findByNombreIgnoreCase("COPA AMERICA 2024")).isPresent();

        List<Album> filtrados = albumRepository.findByNombreContainingIgnoreCaseOrderByIdAsc("america");
        assertThat(filtrados).hasSize(1);
        assertThat(filtrados.get(0).getId()).isEqualTo(a2.getId());

        List<Album> todos = albumRepository.findAllByOrderByIdAsc();
        assertThat(todos).extracting(Album::getId).containsExactly(a1.getId(), a2.getId());
    }

    @Test
    void debeCargarLaminasConEntityGraphDespuesDeLimpiarContexto() {
        Album album = albumRepository.saveAndFlush(crearAlbum("Album EntityGraph", "Panini"));
        laminaRepository.saveAndFlush(crearLamina(album, "ARG-10", "Lionel Messi", TipoLamina.DORADA, 3));
        laminaRepository.saveAndFlush(crearLamina(album, "CHI-01", "Escudo Chile", TipoLamina.HOLOGRAFICA, 0));

        entityManager.flush();
        entityManager.clear();

        Album cargado = albumRepository.findConLaminasById(album.getId()).orElseThrow();
        assertThat(cargado.getLaminas()).hasSize(2);
        assertThat(cargado.getLaminas())
                .extracting(Lamina::getCodigo)
                .containsExactlyInAnyOrder("ARG-10", "CHI-01");
    }

    @Test
    void debeCalcularResumenPorAlbumYResumenGlobalIncluyendoAlbumVacio() {
        Album conLaminas = albumRepository.saveAndFlush(crearAlbum("Album Con Laminas", "Panini"));
        Album vacio = albumRepository.saveAndFlush(crearAlbum("Album Vacio", "Salo"));

        laminaRepository.saveAndFlush(crearLamina(conLaminas, "C-01", "Faltante 1", TipoLamina.COMUN, 0));
        laminaRepository.saveAndFlush(crearLamina(conLaminas, "C-02", "Tenida 1", TipoLamina.COMUN, 1));
        laminaRepository.saveAndFlush(crearLamina(conLaminas, "C-03", "Repetida 3", TipoLamina.ESPECIAL, 3));
        laminaRepository.saveAndFlush(crearLamina(conLaminas, "C-04", "Repetida 4", TipoLamina.DORADA, 4));

        entityManager.flush();
        entityManager.clear();

        AlbumResumenProjection resumen = albumRepository.obtenerResumenPorAlbumId(conLaminas.getId()).orElseThrow();
        assertThat(resumen.getAlbumId()).isEqualTo(conLaminas.getId());
        assertThat(resumen.getTotalLaminas()).isEqualTo(4L);
        assertThat(resumen.getTenidas()).isEqualTo(3L);
        assertThat(resumen.getFaltantes()).isEqualTo(1L);
        assertThat(resumen.getConRepetidas()).isEqualTo(2L);
        assertThat(resumen.getTotalEjemplaresRepetidos()).isEqualTo(5L);

        List<AlbumResumenProjection> globales = albumRepository.obtenerResumenTodosLosAlbumes();
        assertThat(globales).hasSize(2);

        AlbumResumenProjection resumenVacio = globales.stream()
                .filter(r -> r.getAlbumId().equals(vacio.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(resumenVacio.getTotalLaminas()).isEqualTo(0L);
        assertThat(resumenVacio.getTenidas()).isEqualTo(0L);
        assertThat(resumenVacio.getFaltantes()).isEqualTo(0L);
        assertThat(resumenVacio.getConRepetidas()).isEqualTo(0L);
        assertThat(resumenVacio.getTotalEjemplaresRepetidos()).isEqualTo(0L);
    }

    private Album crearAlbum(String nombre, String editorial) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setEditorial(editorial);
        album.setDescripcion("Descripcion de prueba");
        album.setFechaLanzamiento(LocalDate.of(2026, 3, 15));
        album.setTipoLaminas("Comunes, Especiales y Holograficas");
        return album;
    }

    private Lamina crearLamina(Album album, String codigo, String nombre, TipoLamina tipo, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipo);
        lamina.setCantidad(cantidad);
        return lamina;
    }
}
