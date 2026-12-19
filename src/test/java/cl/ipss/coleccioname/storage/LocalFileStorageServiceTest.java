package cl.ipss.coleccioname.storage;

import cl.ipss.coleccioname.exception.ArchivoInvalidoException;
import cl.ipss.coleccioname.exception.TipoArchivoNoSoportadoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas unitarias de seguridad y almacenamiento local para {@link LocalFileStorageService}.
 */
class LocalFileStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalFileStorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new LocalFileStorageService(tempDir.toString());
    }

    @Test
    void debeGuardarImagenesJpgPngYWebpConNombreUuidYEliminarLocales() throws Exception {
        MockMultipartFile png = new MockMultipartFile("archivo", "messi.png", "image/png", new byte[]{1, 2, 3, 4});
        MockMultipartFile jpg = new MockMultipartFile("archivo", "portada.jpg", "image/jpeg", new byte[]{5, 6, 7});
        MockMultipartFile webp = new MockMultipartFile("archivo", "escudo.webp", "image/webp", new byte[]{8, 9, 10});

        String urlPng = storageService.guardarImagen(png, "laminas");
        String urlJpg = storageService.guardarImagen(jpg, "albumes");
        String urlWebp = storageService.guardarImagen(webp, "laminas");

        assertThat(urlPng).startsWith("/uploads/laminas/").endsWith(".png");
        assertThat(urlJpg).startsWith("/uploads/albumes/").endsWith(".jpg");
        assertThat(urlWebp).startsWith("/uploads/laminas/").endsWith(".webp");

        Path archivoPng = tempDir.resolve(urlPng.replaceFirst("^/uploads/", ""));
        assertThat(Files.exists(archivoPng)).isTrue();

        storageService.eliminarSiEsLocal(urlPng);
        assertThat(Files.exists(archivoPng)).isFalse();

        // URL externa o nula no debe fallar
        storageService.eliminarSiEsLocal("https://ejemplo.cl/externa.png");
        storageService.eliminarSiEsLocal(null);
    }

    @Test
    void debeRechazarArchivoVacioYTamanoExcedido() {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "vacio.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> storageService.guardarImagen(vacio, "laminas"))
                .isInstanceOf(ArchivoInvalidoException.class);

        byte[] excedido = new byte[(5 * 1024 * 1024) + 1];
        MockMultipartFile pesado = new MockMultipartFile("archivo", "grande.jpg", "image/jpeg", excedido);
        assertThatThrownBy(() -> storageService.guardarImagen(pesado, "laminas"))
                .isInstanceOf(ArchivoInvalidoException.class);
    }

    @Test
    void debeRechazarMimeNoPermitidoYExtensionIncoherente() {
        MockMultipartFile texto = new MockMultipartFile("archivo", "nota.txt", "text/plain", "hola".getBytes());
        assertThatThrownBy(() -> storageService.guardarImagen(texto, "laminas"))
                .isInstanceOf(TipoArchivoNoSoportadoException.class);

        MockMultipartFile extIncoherente = new MockMultipartFile("archivo", "falsa.txt", "image/png", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> storageService.guardarImagen(extIncoherente, "laminas"))
                .isInstanceOf(TipoArchivoNoSoportadoException.class);
    }

    @Test
    void debePrevenirPathTraversalEnSubcarpetaYNombreDeArchivo() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "../../evil.png", "image/png", new byte[]{1, 2, 3});

        assertThatThrownBy(() -> storageService.guardarImagen(archivo, "../etc"))
                .isInstanceOf(ArchivoInvalidoException.class);

        // Con subcarpeta valida, el nombre con .. se ignora porque se genera UUID y se mantiene dentro de tempDir
        String url = storageService.guardarImagen(archivo, "laminas");
        Path destino = tempDir.resolve(url.replaceFirst("^/uploads/", "")).normalize();
        assertThat(destino.startsWith(tempDir.toAbsolutePath().normalize())).isTrue();
        assertThat(url).doesNotContain("..");
    }
}
