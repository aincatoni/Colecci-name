package cl.ipss.coleccioname.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuracion de OpenAPI 3 y Swagger UI para la documentacion interactiva de ColeccionaMe.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Define la metadata general de la especificacion OpenAPI 3.
     *
     * @return instancia configurada de {@link OpenAPI}
     */
    @Bean
    public OpenAPI coleccionameOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ColeccionaMe API")
                        .version("1.0.0")
                        .description("API REST para gestion de albumes de laminas, carga masiva atomica, "
                                + "control de faltantes y repetidas, carga de fotos y auditoria en tiempo real.")
                        .contact(new Contact()
                                .name("Grupo 06 - IPSS (Ain Cortes & Pia Alarcon)")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Servidor local de desarrollo")
                ));
    }
}
