package cl.ipss.coleccioname.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador de entrada principal de la interfaz web.
 * Redirige la raiz del sitio hacia el listado de albumes.
 */
@Controller
public class HomeWebController {

    /**
     * Redirige la ruta raiz {@code /} hacia {@code /albumes}.
     *
     * @return redireccion hacia el dashboard de albumes
     */
    @GetMapping("/")
    public String inicio() {
        return "redirect:/albumes";
    }
}
