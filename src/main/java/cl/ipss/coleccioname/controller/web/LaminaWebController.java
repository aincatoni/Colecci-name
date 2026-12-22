package cl.ipss.coleccioname.controller.web;

import cl.ipss.coleccioname.dto.request.AjusteCantidadRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteItemRequest;
import cl.ipss.coleccioname.dto.request.LaminaLoteRequest;
import cl.ipss.coleccioname.dto.request.LaminaRequest;
import cl.ipss.coleccioname.dto.response.AlbumResponse;
import cl.ipss.coleccioname.dto.response.LaminaResponse;
import cl.ipss.coleccioname.dto.response.LoteResultadoResponse;
import cl.ipss.coleccioname.exception.ArchivoInvalidoException;
import cl.ipss.coleccioname.exception.ConflictoNegocioException;
import cl.ipss.coleccioname.exception.ReglaNegocioException;
import cl.ipss.coleccioname.exception.TipoArchivoNoSoportadoException;
import cl.ipss.coleccioname.model.ModoCargaLote;
import cl.ipss.coleccioname.model.TipoLamina;
import cl.ipss.coleccioname.service.AlbumService;
import cl.ipss.coleccioname.service.LaminaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Controlador Web MVC para la gestion de laminas, ajuste rapido de cantidades,
 * carga masiva por lote y listados de faltantes y repetidas.
 */
@Controller
@RequiredArgsConstructor
public class LaminaWebController {

    private static final String ORIGEN_WEB = "WEB";
    private static final Set<String> CAMPOS_LAMINA_REQUEST = Set.of(
            "codigo", "numeroOrden", "nombre", "tipoLamina", "seccion", "fechaLanzamiento", "imagenUrl", "cantidad"
    );

    private final AlbumService albumService;
    private final LaminaService laminaService;
    private final Validator validator;

    /**
     * Configura el enlace de datos de formularios de lamina individual convirtiendo cadenas vacias a {@code null}.
     *
     * @param binder enlazador web de Spring MVC
     */
    @InitBinder("laminaRequest")
    public void initLaminaBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setAllowedFields(
                "codigo",
                "numeroOrden",
                "nombre",
                "tipoLamina",
                "seccion",
                "fechaLanzamiento",
                "imagenUrl",
                "cantidad"
        );
    }

    /**
     * Restringe los campos permitidos para el formulario web de carga masiva.
     *
     * @param binder enlazador web de Spring MVC
     */
    @InitBinder("loteForm")
    public void initLoteBinder(WebDataBinder binder) {
        binder.setAllowedFields("modo", "lineasTexto");
    }

    /**
     * Muestra el formulario de alta de una nueva lamina en un album.
     *
     * @param albumId identificador del album
     * @param model   modelo de la vista
     * @return plantilla {@code laminas/formulario}
     */
    @GetMapping("/albumes/{albumId}/laminas/nueva")
    public String mostrarFormularioNueva(@PathVariable Long albumId, Model model) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        LaminaRequest request = new LaminaRequest();
        request.setCantidad(0);
        request.setTipoLamina(TipoLamina.COMUN);

        model.addAttribute("album", album);
        model.addAttribute("laminaRequest", request);
        model.addAttribute("tipos", TipoLamina.values());
        model.addAttribute("modoEdicion", false);
        model.addAttribute("seccionActiva", "albumes");
        return "laminas/formulario";
    }

    /**
     * Crea una nueva lamina dentro del album con foto opcional mediante PRG.
     *
     * @param albumId            identificador del album
     * @param request            datos de la lamina
     * @param bindingResult      resultado de validacion
     * @param foto               archivo de foto opcional
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash
     * @return redireccion al detalle del album o vista de formulario ante errores
     */
    @PostMapping("/albumes/{albumId}/laminas")
    public String crear(@PathVariable Long albumId,
                        @Valid @ModelAttribute("laminaRequest") LaminaRequest request,
                        BindingResult bindingResult,
                        @RequestParam(value = "foto", required = false) MultipartFile foto,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        if (bindingResult.hasErrors()) {
            prepararModeloFormulario(album, null, false, model);
            return "laminas/formulario";
        }

        LaminaResponse creada;
        try {
            creada = laminaService.crear(albumId, request, ORIGEN_WEB);
        } catch (ReglaNegocioException ex) {
            registrarErrorRegla(ex, bindingResult, model);
            prepararModeloFormulario(album, null, false, model);
            return "laminas/formulario";
        } catch (ConflictoNegocioException ex) {
            model.addAttribute("errorGlobal", ex.getMessage());
            prepararModeloFormulario(album, null, false, model);
            return "laminas/formulario";
        }

        if (foto != null && !foto.isEmpty()) {
            try {
                laminaService.subirFoto(albumId, creada.getId(), foto, ORIGEN_WEB);
            } catch (ArchivoInvalidoException | TipoArchivoNoSoportadoException ex) {
                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "Lámina creada, pero no se pudo subir la foto: " + ex.getMessage()
                );
                return "redirect:/albumes/" + albumId + "/laminas/" + creada.getId() + "/editar";
            }
        }

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "Lámina '" + creada.getCodigo() + "' agregada correctamente."
        );
        return "redirect:/albumes/" + albumId;
    }

    /**
     * Muestra el formulario de edicion de una lamina existente.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param model    modelo de la vista
     * @return plantilla {@code laminas/formulario}
     */
    @GetMapping("/albumes/{albumId}/laminas/{laminaId}/editar")
    public String mostrarFormularioEditar(@PathVariable Long albumId,
                                          @PathVariable Long laminaId,
                                          Model model) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        LaminaResponse lamina = laminaService.obtenerPorId(albumId, laminaId);

        LaminaRequest request = new LaminaRequest();
        request.setCodigo(lamina.getCodigo());
        request.setNumeroOrden(lamina.getNumeroOrden());
        request.setNombre(lamina.getNombre());
        request.setTipoLamina(lamina.getTipoLamina());
        request.setSeccion(lamina.getSeccion());
        request.setFechaLanzamiento(lamina.getFechaLanzamiento());
        request.setImagenUrl(lamina.getImagenUrl());
        request.setCantidad(lamina.getCantidad());

        model.addAttribute("laminaRequest", request);
        prepararModeloFormulario(album, lamina, true, model);
        return "laminas/formulario";
    }

    /**
     * Actualiza una lamina existente y opcionalmente reemplaza o elimina su foto.
     *
     * @param albumId            identificador del album
     * @param laminaId           identificador de la lamina
     * @param request            datos actualizados
     * @param bindingResult      resultado de validacion
     * @param foto               nueva foto opcional
     * @param eliminarFoto       indica si se debe quitar la foto actual
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash
     * @return redireccion al detalle del album o vista de formulario ante errores
     */
    @PostMapping("/albumes/{albumId}/laminas/{laminaId}")
    public String actualizar(@PathVariable Long albumId,
                             @PathVariable Long laminaId,
                             @Valid @ModelAttribute("laminaRequest") LaminaRequest request,
                             BindingResult bindingResult,
                             @RequestParam(value = "foto", required = false) MultipartFile foto,
                             @RequestParam(value = "eliminarFoto", defaultValue = "false") boolean eliminarFoto,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        LaminaResponse laminaActual = laminaService.obtenerPorId(albumId, laminaId);

        if (bindingResult.hasErrors()) {
            prepararModeloFormulario(album, laminaActual, true, model);
            return "laminas/formulario";
        }

        try {
            LaminaResponse actualizada = laminaService.actualizar(albumId, laminaId, request, ORIGEN_WEB);
            if (foto != null && !foto.isEmpty()) {
                laminaService.subirFoto(albumId, laminaId, foto, ORIGEN_WEB);
            } else if (eliminarFoto) {
                laminaService.eliminarFoto(albumId, laminaId, ORIGEN_WEB);
            }
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Lámina '" + actualizada.getCodigo() + "' actualizada correctamente."
            );
            return "redirect:/albumes/" + albumId;
        } catch (ReglaNegocioException ex) {
            registrarErrorRegla(ex, bindingResult, model);
            prepararModeloFormulario(album, laminaActual, true, model);
            return "laminas/formulario";
        } catch (ConflictoNegocioException | ArchivoInvalidoException | TipoArchivoNoSoportadoException ex) {
            model.addAttribute("errorGlobal", ex.getMessage());
            prepararModeloFormulario(album, laminaActual, true, model);
            return "laminas/formulario";
        }
    }

    /**
     * Ajusta rapidamente la cantidad de ejemplares de una lamina mediante incremento o decremento.
     *
     * @param albumId            identificador del album
     * @param laminaId           identificador de la lamina
     * @param delta              variacion a aplicar (+1 o -1)
     * @param retorno            ruta logica opcional para redirigir tras el ajuste
     * @param redirectAttributes atributos flash
     * @return redireccion segura a la vista origen
     */
    @PostMapping("/albumes/{albumId}/laminas/{laminaId}/cantidad")
    public String ajustarCantidad(@PathVariable Long albumId,
                                  @PathVariable Long laminaId,
                                  @RequestParam Integer delta,
                                  @RequestParam(required = false) String retorno,
                                  RedirectAttributes redirectAttributes) {
        AjusteCantidadRequest request = new AjusteCantidadRequest();
        request.setDelta(delta);

        try {
            LaminaResponse actualizada = laminaService.ajustarCantidad(albumId, laminaId, request, ORIGEN_WEB);
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Cantidad de '" + actualizada.getCodigo() + "' actualizada a " + actualizada.getCantidad() + "."
            );
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }

        return resolverRedireccionCantidad(albumId, retorno);
    }

    /**
     * Muestra el formulario de carga masiva atomica de laminas para un album.
     *
     * @param albumId identificador del album
     * @param model   modelo de la vista
     * @return plantilla {@code laminas/lote}
     */
    @GetMapping("/albumes/{albumId}/laminas/lote")
    public String mostrarFormularioLote(@PathVariable Long albumId, Model model) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        model.addAttribute("album", album);
        model.addAttribute("loteForm", new LaminaLoteWebForm());
        model.addAttribute("modos", ModoCargaLote.values());
        model.addAttribute("tipos", TipoLamina.values());
        model.addAttribute("seccionActiva", "albumes");
        return "laminas/lote";
    }

    /**
     * Procesa la carga masiva atomica de laminas ingresadas en formato texto estructurado.
     *
     * @param albumId            identificador del album
     * @param loteForm           datos del formulario de lote
     * @param model              modelo de la vista
     * @param redirectAttributes atributos flash
     * @return redireccion al detalle del album o vista de lote ante errores
     */
    @PostMapping("/albumes/{albumId}/laminas/lote")
    public String procesarLote(@PathVariable Long albumId,
                               @ModelAttribute("loteForm") LaminaLoteWebForm loteForm,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        AlbumResponse album = albumService.obtenerPorId(albumId);
        List<String> erroresLote = new ArrayList<>();
        List<LaminaLoteItemRequest> items = parsearLineasLote(loteForm.getLineasTexto(), erroresLote);

        if (items.isEmpty() && erroresLote.isEmpty()) {
            erroresLote.add("Debe ingresar al menos una línea de lámina para procesar el lote.");
        }

        if (!erroresLote.isEmpty()) {
            prepararModeloLote(album, loteForm, erroresLote, "Se encontraron errores en el listado ingresado.", model);
            return "laminas/lote";
        }

        LaminaLoteRequest loteRequest = new LaminaLoteRequest();
        loteRequest.setModo(loteForm.getModo() != null ? loteForm.getModo() : ModoCargaLote.CREAR_O_SUMAR);
        loteRequest.setLaminas(items);

        try {
            LoteResultadoResponse resultado = laminaService.cargarLote(albumId, loteRequest, ORIGEN_WEB);
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Carga masiva completada: " + resultado.getTotalProcesadas() + " procesadas ("
                            + resultado.getCreadas() + " creadas, " + resultado.getActualizadas() + " actualizadas)."
            );
            return "redirect:/albumes/" + albumId;
        } catch (ReglaNegocioException | ConflictoNegocioException ex) {
            prepararModeloLote(album, loteForm, erroresLote, ex.getMessage(), model);
            return "laminas/lote";
        }
    }

    /**
     * Muestra la confirmacion previa para eliminar una lamina.
     *
     * @param albumId  identificador del album
     * @param laminaId identificador de la lamina
     * @param model    modelo de la vista
     * @return plantilla {@code laminas/eliminar}
     */
    @GetMapping("/albumes/{albumId}/laminas/{laminaId}/eliminar")
    public String confirmarEliminacion(@PathVariable Long albumId,
                                       @PathVariable Long laminaId,
                                       Model model) {
        model.addAttribute("album", albumService.obtenerPorId(albumId));
        model.addAttribute("lamina", laminaService.obtenerPorId(albumId, laminaId));
        model.addAttribute("seccionActiva", "albumes");
        return "laminas/eliminar";
    }

    /**
     * Elimina una lamina confirmada por el usuario y redirige al detalle del album.
     *
     * @param albumId            identificador del album
     * @param laminaId           identificador de la lamina
     * @param redirectAttributes atributos flash
     * @return redireccion al detalle del album
     */
    @PostMapping("/albumes/{albumId}/laminas/{laminaId}/eliminar")
    public String eliminar(@PathVariable Long albumId,
                           @PathVariable Long laminaId,
                           RedirectAttributes redirectAttributes) {
        laminaService.eliminar(albumId, laminaId, ORIGEN_WEB);
        redirectAttributes.addFlashAttribute("mensajeExito", "Lámina eliminada correctamente.");
        return "redirect:/albumes/" + albumId;
    }

    /**
     * Muestra el listado global de laminas faltantes ({@code cantidad == 0}) en todos los albumes.
     *
     * @param model modelo de la vista
     * @return plantilla {@code laminas/faltantes}
     */
    @GetMapping("/faltantes")
    public String listarFaltantesGlobales(Model model) {
        model.addAttribute("faltantes", laminaService.listarFaltantesGlobales());
        model.addAttribute("esGlobal", true);
        model.addAttribute("retornoVista", "faltantes");
        model.addAttribute("seccionActiva", "faltantes");
        return "laminas/faltantes";
    }

    /**
     * Muestra el listado de laminas faltantes de un album especifico.
     *
     * @param albumId identificador del album
     * @param model   modelo de la vista
     * @return plantilla {@code laminas/faltantes}
     */
    @GetMapping("/albumes/{albumId}/faltantes")
    public String listarFaltantesPorAlbum(@PathVariable Long albumId, Model model) {
        model.addAttribute("album", albumService.obtenerPorId(albumId));
        model.addAttribute("faltantes", laminaService.listarFaltantesPorAlbum(albumId));
        model.addAttribute("esGlobal", false);
        model.addAttribute("retornoVista", "album-faltantes");
        model.addAttribute("seccionActiva", "faltantes");
        return "laminas/faltantes";
    }

    /**
     * Muestra el listado global de laminas repetidas ({@code cantidad >= 2}) en todos los albumes.
     *
     * @param model modelo de la vista
     * @return plantilla {@code laminas/repetidas}
     */
    @GetMapping("/repetidas")
    public String listarRepetidasGlobales(Model model) {
        model.addAttribute("repetidas", laminaService.listarRepetidasGlobales());
        model.addAttribute("esGlobal", true);
        model.addAttribute("retornoVista", "repetidas");
        model.addAttribute("seccionActiva", "repetidas");
        return "laminas/repetidas";
    }

    /**
     * Muestra el listado de laminas repetidas de un album especifico.
     *
     * @param albumId identificador del album
     * @param model   modelo de la vista
     * @return plantilla {@code laminas/repetidas}
     */
    @GetMapping("/albumes/{albumId}/repetidas")
    public String listarRepetidasPorAlbum(@PathVariable Long albumId, Model model) {
        model.addAttribute("album", albumService.obtenerPorId(albumId));
        model.addAttribute("repetidas", laminaService.listarRepetidasPorAlbum(albumId));
        model.addAttribute("esGlobal", false);
        model.addAttribute("retornoVista", "album-repetidas");
        model.addAttribute("seccionActiva", "repetidas");
        return "laminas/repetidas";
    }

    private void prepararModeloFormulario(AlbumResponse album,
                                          LaminaResponse lamina,
                                          boolean modoEdicion,
                                          Model model) {
        model.addAttribute("album", album);
        model.addAttribute("lamina", lamina);
        model.addAttribute("laminaId", lamina != null ? lamina.getId() : null);
        model.addAttribute("tipos", TipoLamina.values());
        model.addAttribute("modoEdicion", modoEdicion);
        model.addAttribute("seccionActiva", "albumes");
    }

    private void prepararModeloLote(AlbumResponse album,
                                    LaminaLoteWebForm loteForm,
                                    List<String> erroresLote,
                                    String errorGlobal,
                                    Model model) {
        model.addAttribute("album", album);
        model.addAttribute("loteForm", loteForm);
        model.addAttribute("modos", ModoCargaLote.values());
        model.addAttribute("tipos", TipoLamina.values());
        model.addAttribute("erroresLote", erroresLote);
        model.addAttribute("errorGlobal", errorGlobal);
        model.addAttribute("seccionActiva", "albumes");
    }

    private void registrarErrorRegla(ReglaNegocioException ex, BindingResult bindingResult, Model model) {
        if (ex.getCampo() != null && CAMPOS_LAMINA_REQUEST.contains(ex.getCampo())) {
            bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
        } else {
            model.addAttribute("errorGlobal", ex.getMessage());
        }
    }

    private String resolverRedireccionCantidad(Long albumId, String retorno) {
        if ("faltantes".equals(retorno)) {
            return "redirect:/faltantes";
        }
        if ("album-faltantes".equals(retorno)) {
            return "redirect:/albumes/" + albumId + "/faltantes";
        }
        if ("repetidas".equals(retorno)) {
            return "redirect:/repetidas";
        }
        if ("album-repetidas".equals(retorno)) {
            return "redirect:/albumes/" + albumId + "/repetidas";
        }
        return "redirect:/albumes/" + albumId;
    }

    private List<LaminaLoteItemRequest> parsearLineasLote(String lineasTexto, List<String> errores) {
        List<LaminaLoteItemRequest> items = new ArrayList<>();
        if (lineasTexto == null || lineasTexto.isBlank()) {
            return items;
        }

        String[] lineas = lineasTexto.split("\\R");
        for (int i = 0; i < lineas.length; i++) {
            int numeroLinea = i + 1;
            String linea = lineas[i].trim();
            if (linea.isEmpty() || linea.startsWith("#")) {
                continue;
            }

            String[] partes = linea.split(";", -1);
            if (partes.length < 4 || partes.length > 6) {
                errores.add("Línea " + numeroLinea + ": formato esperado CODIGO;NOMBRE;TIPO;CANTIDAD[;SECCION[;ORDEN]].");
                continue;
            }

            LaminaLoteItemRequest item = new LaminaLoteItemRequest();
            item.setCodigo(partes[0].trim());
            item.setNombre(partes[1].trim());

            String tipoTexto = partes[2].trim().toUpperCase(Locale.ROOT);
            try {
                item.setTipoLamina(TipoLamina.valueOf(tipoTexto));
            } catch (IllegalArgumentException ex) {
                errores.add("Línea " + numeroLinea + ": tipo de lámina inválido '" + partes[2].trim()
                        + "'. Permitidos: COMUN, ESPECIAL, HOLOGRAFICA, DORADA, LIMITADA.");
                continue;
            }

            try {
                item.setCantidad(Integer.parseInt(partes[3].trim()));
            } catch (NumberFormatException ex) {
                errores.add("Línea " + numeroLinea + ": la cantidad debe ser un número entero válido.");
                continue;
            }

            if (partes.length >= 5 && !partes[4].isBlank()) {
                item.setSeccion(partes[4].trim());
            }

            if (partes.length == 6 && !partes[5].isBlank()) {
                try {
                    item.setNumeroOrden(Integer.parseInt(partes[5].trim()));
                } catch (NumberFormatException ex) {
                    errores.add("Línea " + numeroLinea + ": el número de orden debe ser un entero válido.");
                    continue;
                }
            }

            Set<ConstraintViolation<LaminaLoteItemRequest>> violaciones = validator.validate(item);
            if (!violaciones.isEmpty()) {
                for (ConstraintViolation<LaminaLoteItemRequest> violacion : violaciones) {
                    errores.add("Línea " + numeroLinea + " (" + violacion.getPropertyPath() + "): "
                            + violacion.getMessage());
                }
                continue;
            }

            items.add(item);
        }

        return items;
    }
}
