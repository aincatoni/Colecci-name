package cl.ipss.coleccioname.storage;

import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

/**
 * Contrato de almacenamiento de imagenes opcionales para albumes y laminas.
 */
public interface StorageService {

    /**
     * Valida y almacena una imagen en una subcarpeta segura del repositorio local.
     *
     * @param archivo    archivo recibido via {@code multipart/form-data}
     * @param subcarpeta subcarpeta de destino (ej. {@code "laminas"} o {@code "albumes"})
     * @return ruta relativa publica (ej. {@code "/uploads/laminas/{uuid}.png"})
     */
    String guardarImagen(MultipartFile archivo, String subcarpeta);

    /**
     * Elimina el archivo fisico si la URL corresponde a una ruta local {@code /uploads/...}.
     *
     * @param imagenUrl URL o ruta almacenada en la entidad
     */
    void eliminarSiEsLocal(String imagenUrl);

    /**
     * Retorna la ruta base normalizada donde se almacenan los archivos subidos.
     *
     * @return ruta absoluta normalizada del directorio de cargas
     */
    Path obtenerDirectorioBase();
}
