package cl.ipss.coleccioname;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada principal de la aplicacion ColeccionaMe.
 * <p>
 * Sistema de gestion de albumes y laminas para coleccionistas con Spring Boot,
 * Spring Data JPA, MySQL, Swagger UI y Thymeleaf.
 * </p>
 */
@SpringBootApplication
public class ColeccionameApplication {

    /**
     * Inicia el contexto de Spring Boot.
     *
     * @param args argumentos de linea de comandos
     */
    public static void main(String[] args) {
        SpringApplication.run(ColeccionameApplication.class, args);
    }
}
