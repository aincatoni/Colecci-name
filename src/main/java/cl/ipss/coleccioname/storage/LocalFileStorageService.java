package cl.ipss.coleccioname.storage;

import cl.ipss.coleccioname.exception.ArchivoInvalidoException;
import cl.ipss.coleccioname.exception.TipoArchivoNoSoportadoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Implementacion local y segura de {@link StorageService} que almacena imagenes en disco
 * previniendo ataques de <em>path traversal</em> y validando MIME, extension y tamano maximo (5 MB).
 */
@Service
public class LocalFileStorageService implements StorageService {

    private static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final String PREFIJO_PUBLICO = "/uploads/";
    private static final Pattern PATRON_SUBCARPETA = Pattern.compile("^[a-zA-Z0-9_-]+$");
    private static final Map<String, Set<String>> MIME_EXTENSIONES = Map.of(
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png"),
            "image/webp", Set.of("webp")
    );

    private final Path directorioBase;

    /**
     * Inicializa el almacenamiento local sobre el directorio configurado.
     *
     * @param uploadsDir ruta del directorio de cargas ({@code app.uploads.dir})
     */
    public LocalFileStorageService(@Value("${app.uploads.dir:./uploads}") String uploadsDir) {
        this.directorioBase = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    @Override
    public String guardarImagen(MultipartFile archivo, String subcarpeta) {
        String carpetaSegura = validarSubcarpeta(subcarpeta);
        if (archivo == null || archivo.isEmpty()) {
            throw new ArchivoInvalidoException("Debe seleccionar un archivo de imagen no vacio");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ArchivoInvalidoException("El archivo supera el tamano maximo permitido de 5 MB");
        }

        String mime = archivo.getContentType() != null
                ? archivo.getContentType().toLowerCase(Locale.ROOT).trim()
                : "";
        Set<String> extensionesPermitidas = MIME_EXTENSIONES.get(mime);
        if (extensionesPermitidas == null) {
            throw new TipoArchivoNoSoportadoException("Solo se permiten imagenes JPG, PNG o WEBP");
        }

        String extension = resolverExtensionSegura(archivo.getOriginalFilename(), extensionesPermitidas);
        String nombreArchivo = UUID.randomUUID() + "." + extension;

        try {
            Path carpetaDestino = directorioBase.resolve(carpetaSegura).normalize();
            if (!carpetaDestino.startsWith(directorioBase)) {
                throw new ArchivoInvalidoException("Ruta de destino invalida");
            }
            Files.createDirectories(carpetaDestino);

            Path archivoDestino = carpetaDestino.resolve(nombreArchivo).normalize();
            if (!archivoDestino.startsWith(carpetaDestino)) {
                throw new ArchivoInvalidoException("Nombre de archivo invalido");
            }

            try (InputStream input = archivo.getInputStream()) {
                Files.copy(input, archivoDestino, StandardCopyOption.REPLACE_EXISTING);
            }
            return PREFIJO_PUBLICO + carpetaSegura + "/" + nombreArchivo;
        } catch (IOException ex) {
            throw new ArchivoInvalidoException("No fue posible guardar la imagen en disco");
        }
    }

    @Override
    public void eliminarSiEsLocal(String imagenUrl) {
        if (imagenUrl == null || !imagenUrl.startsWith(PREFIJO_PUBLICO)) {
            return;
        }
        String rutaRelativa = imagenUrl.substring(PREFIJO_PUBLICO.length());
        if (rutaRelativa.isBlank() || rutaRelativa.contains("..")) {
            return;
        }
        Path objetivo = directorioBase.resolve(rutaRelativa).normalize();
        if (!objetivo.startsWith(directorioBase)) {
            return;
        }
        try {
            Files.deleteIfExists(objetivo);
        } catch (IOException ignored) {
            // No interrumpir flujo principal si el archivo ya no existe o no puede borrarse
        }
    }

    @Override
    public Path obtenerDirectorioBase() {
        return directorioBase;
    }

    private String validarSubcarpeta(String subcarpeta) {
        if (subcarpeta == null || !PATRON_SUBCARPETA.matcher(subcarpeta.trim()).matches()) {
            throw new ArchivoInvalidoException("Subcarpeta de almacenamiento invalida");
        }
        return subcarpeta.trim();
    }

    private String resolverExtensionSegura(String originalFilename, Set<String> extensionesPermitidas) {
        if (originalFilename != null && !originalFilename.isBlank()) {
            int ultimoPunto = originalFilename.lastIndexOf('.');
            if (ultimoPunto >= 0 && ultimoPunto < originalFilename.length() - 1) {
                String ext = originalFilename.substring(ultimoPunto + 1).toLowerCase(Locale.ROOT).trim();
                if (!extensionesPermitidas.contains(ext)) {
                    throw new TipoArchivoNoSoportadoException(
                            "La extension del archivo no corresponde al tipo MIME de imagen permitido");
                }
                return ext;
            }
        }
        if (extensionesPermitidas.contains("jpg")) {
            return "jpg";
        }
        return extensionesPermitidas.iterator().next();
    }
}
