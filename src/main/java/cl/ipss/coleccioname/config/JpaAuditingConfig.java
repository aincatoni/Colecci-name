package cl.ipss.coleccioname.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Configuracion de JPA Auditing separada de {@code @SpringBootApplication}
 * para evitar conflictos en pruebas aisladas de capa web ({@code @WebMvcTest}).
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class JpaAuditingConfig {
}
