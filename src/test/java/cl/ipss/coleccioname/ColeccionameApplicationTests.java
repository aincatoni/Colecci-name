package cl.ipss.coleccioname;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test de arranque del contexto Spring Boot sobre perfil {@code test} (H2 en modo MySQL).
 */
@SpringBootTest
@ActiveProfiles("test")
class ColeccionameApplicationTests {

    @Test
    void contextLoads() {
    }
}
