package cl.ipss.coleccioname.config;

import cl.ipss.coleccioname.audit.AuditoriaEventoPort;
import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.model.Album;
import cl.ipss.coleccioname.model.Lamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.repository.AlbumRepository;
import cl.ipss.coleccioname.repository.LaminaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Carga datos semilla iniciales de forma idempotente al arrancar la aplicacion
 * cuando {@code app.seed.enabled=true}.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final AlbumRepository albumRepository;
    private final LaminaRepository laminaRepository;
    private final AuditoriaEventoPort auditoriaPort;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) {
        Album mundial = asegurarAlbum(
                "Mundial 2026 — Edicion Oficial",
                "Panini",
                "Album oficial de selecciones participantes 2026",
                LocalDate.of(2026, 3, 15),
                "Comunes, Especiales, Holograficas y Doradas"
        );

        asegurarLamina(mundial, "ARG-10", 10, "Lionel Messi", TipoLamina.DORADA, "Argentina", 3);
        asegurarLamina(mundial, "CHI-01", 1, "Escudo Chile", TipoLamina.HOLOGRAFICA, "Chile", 0);
        asegurarLamina(mundial, "CHI-07", 7, "Alexis Sanchez", TipoLamina.ESPECIAL, "Chile", 1);
        asegurarLamina(mundial, "BRA-09", 9, "Delantero Brasil", TipoLamina.COMUN, "Brasil", 4);
        asegurarLamina(mundial, "ESP-16", 16, "Lamine Yamal", TipoLamina.ESPECIAL, "Espana", 1);
        asegurarLamina(mundial, "FRA-07", 7, "Kylian Mbappe", TipoLamina.LIMITADA, "Francia", 0);

        Album campeonato = asegurarAlbum(
                "Campeonato Nacional 2026",
                "Salo",
                "Coleccion oficial de clubes chilenos temporada 2026",
                LocalDate.of(2026, 2, 1),
                "Comunes y Especiales"
        );

        asegurarLamina(campeonato, "CC-01", 1, "Escudo Colo-Colo", TipoLamina.ESPECIAL, "Colo-Colo", 2);
        asegurarLamina(campeonato, "UCH-10", 10, "Volante Universidad de Chile", TipoLamina.COMUN, "U. de Chile", 1);
        asegurarLamina(campeonato, "UC-09", 9, "Delantero Universidad Catolica", TipoLamina.COMUN, "U. Catolica", 0);
        asegurarLamina(campeonato, "UE-05", 5, "Defensa Union Espanola", TipoLamina.COMUN, "Union Espanola", 1);
    }

    private Album asegurarAlbum(String nombre,
                                String editorial,
                                String descripcion,
                                LocalDate fechaLanzamiento,
                                String tipoLaminas) {
        return albumRepository.findByNombreIgnoreCase(nombre).orElseGet(() -> {
            Album album = new Album();
            album.setNombre(nombre);
            album.setEditorial(editorial);
            album.setDescripcion(descripcion);
            album.setFechaLanzamiento(fechaLanzamiento);
            album.setTipoLaminas(tipoLaminas);
            Album guardado = albumRepository.save(album);
            auditoriaPort.registrar(
                    AccionAuditoria.CREAR,
                    "Album",
                    guardado.getId(),
                    guardado.getId(),
                    "SISTEMA",
                    null,
                    "Seed inicial: " + guardado.getNombre()
            );
            return guardado;
        });
    }

    private void asegurarLamina(Album album,
                                String codigo,
                                int numeroOrden,
                                String nombre,
                                TipoLamina tipoLamina,
                                String seccion,
                                int cantidad) {
        if (laminaRepository.existsByAlbumIdAndCodigoIgnoreCase(album.getId(), codigo)) {
            return;
        }
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setCodigo(codigo);
        lamina.setNumeroOrden(numeroOrden);
        lamina.setNombre(nombre);
        lamina.setTipoLamina(tipoLamina);
        lamina.setSeccion(seccion);
        lamina.setFechaLanzamiento(album.getFechaLanzamiento());
        lamina.setCantidad(cantidad);
        Lamina guardada = laminaRepository.save(lamina);
        auditoriaPort.registrar(
                AccionAuditoria.CREAR,
                "Lamina",
                guardada.getId(),
                album.getId(),
                "SISTEMA",
                null,
                "Seed inicial: " + guardada.getCodigo() + " (cantidad=" + guardada.getCantidad() + ")"
        );
    }
}
