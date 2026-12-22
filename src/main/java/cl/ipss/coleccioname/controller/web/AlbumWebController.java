package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.dto.request.AlbumRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.exception.ArchivoInvalidoException;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.exception.ReglaNegocioException;
import cl.ipss.coleccioname.exception.TipoArchivoNoSoportadoException;
import cl.ipss.coleccioname.model.EstadoLamina;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.service.AlbumService;
import cl.ipss.coleccioname.service.LaminaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controlador Web MVC para el dashboard, ficha, alta, edicion y eliminacion de albumes.
 */
@Controller
@RequestMapping("/albumes")
@RequiredArgsConstructor
public class AlbumWebController {

    private static final String ORIGEN_WEB = "WEB";

    private final AlbumService albumService;
    private final LaminaService laminaService;

    /**
     * Indica la seccion activa en la barra de navegacion para resaltar el enlace actual.
     *
     * @return identificador de seccion {@code "albumes"}
     */
    @ModelAttribute("seccionActiva")
    public String seccionActiva() {
        return "albumes";
    }

    /**
     * Configura el enlace de datos del formulario de albumes convirtiendo cadenas vacias a {@code null}
     * y restringiendo los campos permitidos contra asignacion masiva.
     *
     * @param binder enlazador web de Spring MVC
     */
    @InitBinder("albumRequest")
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setAllowedFields(
                "nombre",
                "editorial",
                "descripcion",
                "imagenUrl",
                "fechaLanzamiento",
                "tipoLaminas"
        );
    }

    /**
     * Muestra el dashboard de albumes con filtro opcional por nombre.
     *
     * @param nombre filtro parcial opcional
     * @param model  modelo de la vista
     * @return plantilla {@code albumes/lista}
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String nombre, Model model) {
        List<AlbumResponse> albumes = albumService.listar(nombre);
        long totalLaminas = 0L;
        long totalTenidas = 0L;
        long totalFaltantes = 0L;
        long totalRepetidas = 0L;
        for (AlbumResponse album : albumes) {
            if (album.getResumen() != null) {
                totalLaminas += album.getResumen().getTotalLaminas();
                totalTenidas += album.getResumen().getTenidas();
                totalFaltantes += album.getResumen().getFaltantes();
                totalRepetidas += album.getResumen().getTotalEjemplaresRepetidos();
            }
        }
        double porcentajeGlobal = totalLaminas > 0
                ? Math.round(((double) totalTenidas * 1000.0) / totalLaminas) / 10.0
                : 0.0;

        model.addAttribute("albumes", albumes);
        model.addAttribute("nombreFiltro", nombre);
        model.addAttribute("resumenGlobalAlbumes", albumes.size());
        model.addAttribute("resumenGlobalTotalLaminas", totalLaminas);
        model.addAttribute("resumenGlobalTenidas", totalTenidas);
        model.addAttribute("resumenGlobalFaltantes", totalFaltantes);
        model.addAttribute("resumenGlobalRepetidas", totalRepetidas);
        model.addAttribute("resumenGlobalPorcentaje", porcentajeGlobal);
        return "albumes/lista";
    }

    /**
     * Muestra el formulario para registrar un nuevo album.
     *
     * @param model modelo de la vista
     * @return plantilla {@code albumes/formulario}
     */
    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        model.addAttribute("albumRequest", new AlbumRequest());
        model.addAttribute("modoEdicion", false);
        return "albumes/formulario";
    }

    /**
     * Procesa la creacion de un nuevo album con soporte opcional de portada mediante PRG.
     *
     * @param request            datos del album
     * @param bindingResult      resultado de validacion
     * @param portada            archivo de portada opcional
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash para redireccion
     * @return redireccion o vista de formulario ante errores
     */
    @PostMapping
    public String crear(@Valid @ModelAttribute("albumRequest") AlbumRequest request,
                        BindingResult bindingResult,
                        @RequestParam(value = "portada", required = false) MultipartFile portada,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("modoEdicion", false);
            return "albumes/formulario";
        }

        AlbumResponse creado;
        try {
            creado = albumService.crear(request, ORIGEN_WEB);
        } catch (ConflictoNegocioException | ReglaNegocioException ex) {
            model.addAttribute("modoEdicion", false);
            model.addAttribute("errorGlobal", ex.getMessage());
            return "albumes/formulario";
        }

        if (portada != null && !portada.isEmpty()) {
            try {
                albumService.subirPortada(creado.getId(), portada, ORIGEN_WEB);
            } catch (ArchivoInvalidoException | TipoArchivoNoSoportadoException ex) {
                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "Álbum creado, pero no se pudo subir la portada: " + ex.getMessage()
                );
                return "redirect:/albumes/" + creado.getId() + "/editar";
            }
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Álbum '" + creado.getNombre() + "' creado correctamente.");
        return "redirect:/albumes";
    }

    /**
     * Muestra la ficha del album y su grilla de laminas con filtros combinables.
     *
     * @param id      identificador del album
     * @param estado  estado derivado opcional
     * @param tipo    tipo de lamina opcional
     * @param seccion seccion opcional
     * @param q       busqueda parcial por codigo, nombre o seccion
     * @param model   modelo de la vista
     * @return plantilla {@code albumes/detalle}
     */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
                          @RequestParam(required = false) EstadoLamina estado,
                          @RequestParam(required = false) TipoLamina tipo,
                          @RequestParam(required = false) String seccion,
                          @RequestParam(required = false) String q,
                          Model model) {
        AlbumResponse album = albumService.obtenerPorId(id);
        model.addAttribute("album", album);
        model.addAttribute("laminas", laminaService.listarPorAlbum(id, estado, tipo, seccion, q));
        model.addAttribute("estados", EstadoLamina.values());
        model.addAttribute("tipos", TipoLamina.values());
        model.addAttribute("secciones", laminaService.listarSeccionesPorAlbum(id));
        model.addAttribute("estadoFiltro", estado);
        model.addAttribute("tipoFiltro", tipo);
        model.addAttribute("seccionFiltro", seccion);
        model.addAttribute("qFiltro", q);
        return "albumes/detalle";
    }

    /**
     * Muestra el formulario de edicion de un album existente.
     *
     * @param id    identificador del album
     * @param model modelo de la vista
     * @return plantilla {@code albumes/formulario}
     */
    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {
        AlbumResponse album = albumService.obtenerPorId(id);
        AlbumRequest form = new AlbumRequest();
        form.setNombre(album.getNombre());
        form.setEditorial(album.getEditorial());
        form.setDescripcion(album.getDescripcion());
        form.setImagenUrl(album.getImagenUrl());
        form.setFechaLanzamiento(album.getFechaLanzamiento());
        form.setTipoLaminas(album.getTipoLaminas());

        model.addAttribute("albumRequest", form);
        model.addAttribute("album", album);
        model.addAttribute("albumId", id);
        model.addAttribute("modoEdicion", true);
        return "albumes/formulario";
    }

    /**
     * Procesa la actualizacion de un album existente y reemplazo opcional de portada.
     *
     * @param id                 identificador del album
     * @param request            datos actualizados
     * @param bindingResult      resultado de validacion
     * @param portada            nueva portada opcional
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash
     * @return redireccion al detalle o formulario con errores
     */
    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("albumRequest") AlbumRequest request,
                             BindingResult bindingResult,
                             @RequestParam(value = "portada", required = false) MultipartFile portada,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarModeloEdicion(id, model);
            return "albumes/formulario";
        }

        try {
            AlbumResponse actualizado = albumService.actualizar(id, request, ORIGEN_WEB);
            if (portada != null && !portada.isEmpty()) {
                albumService.subirPortada(id, portada, ORIGEN_WEB);
            }
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Álbum '" + actualizado.getNombre() + "' actualizado correctamente."
            );
            return "redirect:/albumes/" + id;
        } catch (ConflictoNegocioException | ReglaNegocioException
                 | ArchivoInvalidoException | TipoArchivoNoSoportadoException ex) {
            cargarModeloEdicion(id, model);
            model.addAttribute("errorGlobal", ex.getMessage());
            return "albumes/formulario";
        }
    }

    /**
     * Muestra la pantalla de confirmacion antes de eliminar un album.
     *
     * @param id    identificador del album
     * @param model modelo de la vista
     * @return plantilla {@code albumes/eliminar}
     */
    @GetMapping("/{id}/eliminar")
    public String confirmarEliminacion(@PathVariable Long id, Model model) {
        AlbumResponse album = albumService.obtenerPorId(id);
        model.addAttribute("album", album);
        model.addAttribute("requiereForzar", album.getResumen().getTotalLaminas() > 0);
        return "albumes/eliminar";
    }

    /**
     * Ejecuta la eliminacion de un album, solicitando confirmacion forzada si tiene laminas asociadas.
     *
     * @param id                 identificador del album
     * @param forzar             {@code true} para confirmar borrado en cascada
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash
     * @return redireccion al listado o vista de confirmacion
     */
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           @RequestParam(defaultValue = "false") boolean forzar,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            albumService.eliminar(id, forzar, ORIGEN_WEB);
            redirectAttributes.addFlashAttribute("mensajeExito", "Álbum eliminado correctamente.");
            return "redirect:/albumes";
        } catch (ConflictoNegocioException ex) {
            model.addAttribute("album", albumService.obtenerPorId(id));
            model.addAttribute("errorGlobal", ex.getMessage());
            model.addAttribute("requiereForzar", true);
            return "albumes/eliminar";
        }
    }

    private void cargarModeloEdicion(Long id, Model model) {
        model.addAttribute("album", albumService.obtenerPorId(id));
        model.addAttribute("albumId", id);
        model.addAttribute("modoEdicion", true);
    }
}
