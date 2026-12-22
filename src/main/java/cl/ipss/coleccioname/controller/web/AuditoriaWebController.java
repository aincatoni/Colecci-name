package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.model.AccionAuditoria;
import cl.ipss.coleccioname.service.AlbumService;
import cl.ipss.coleccioname.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controlador Web MVC para consultar la bitacora de auditoria en tiempo real.
 */
@Controller
@RequestMapping("/auditoria")
@RequiredArgsConstructor
public class AuditoriaWebController {

    private final AuditoriaService auditoriaService;
    private final AlbumService albumService;

    /**
     * Indica la seccion activa en la barra de navegacion.
     *
     * @return identificador de seccion {@code "auditoria"}
     */
    @ModelAttribute("seccionActiva")
    public String seccionActiva() {
        return "auditoria";
    }

    /**
     * Lista los eventos de auditoria con filtros opcionales por entidad, accion y album.
     *
     * @param entidad nombre de entidad opcional ({@code Album} o {@code Lamina})
     * @param accion  accion auditada opcional
     * @param albumId identificador de album opcional
     * @param model   modelo de la vista
     * @return plantilla {@code auditoria/lista}
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String entidad,
                         @RequestParam(required = false) AccionAuditoria accion,
                         @RequestParam(required = false) Long albumId,
                         Model model) {
        model.addAttribute("eventos", auditoriaService.listar(entidad, accion, albumId));
        model.addAttribute("albumes", albumService.listar(null));
        model.addAttribute("acciones", AccionAuditoria.values());
        model.addAttribute("entidadFiltro", entidad);
        model.addAttribute("accionFiltro", accion);
        model.addAttribute("albumIdFiltro", albumId);
        return "auditoria/lista";
    }
}
