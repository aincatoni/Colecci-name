package cl.ipss.coleccioname.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Configuracion Web MVC para exponer archivos de imagenes locales bajo {@code /uploads/**}.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final Path directorioUploads;

    /**
     * Inicializa la ruta fisica de archivos cargados.
     *
     * @param uploadsDir ruta configurada en {@code app.uploads.dir}
     */
    public WebMvcConfig(@Value("${app.uploads.dir:./uploads}") String uploadsDir) {
        this.directorioUploads = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = directorioUploads.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
    }
}
