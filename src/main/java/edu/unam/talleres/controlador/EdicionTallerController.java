package edu.unam.talleres.controlador;

import java.time.LocalDate;

import edu.unam.talleres.dto.FormularioEdicionTaller;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.servicio.EdicionTallerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/talleres/editar")
public class EdicionTallerController {

    private final EdicionTallerService ediciones;

    public EdicionTallerController(EdicionTallerService ediciones) {
        this.ediciones = ediciones;
    }

    @GetMapping("")
    public String formulario(@RequestParam(required = false) String tallerId, Model model) {
        Object mensaje = model.getAttribute("mensaje");
        String textoMensaje = mensaje == null ? null : mensaje.toString();
        Long id = identificar(tallerId);
        if (id == null) {
            model.addAttribute("formulario", FormularioEdicionTaller.sinSeleccion(ediciones.editables(), textoMensaje));
            return "editar/formulario";
        }
        return ediciones.buscarParaEditar(id)
                .map(taller -> {
                    model.addAttribute("formulario", new FormularioEdicionTaller(ediciones.editables(),
                            taller.id().toString(), taller.nombre(), Fechas.texto(taller.fecha()),
                            Fechas.texto(taller.fechaLimite()), Integer.toString(taller.cupo()), true, null,
                            textoMensaje));
                    return "editar/formulario";
                })
                .orElse("redirect:/talleres/editar");
    }

    @PostMapping("")
    public String confirmar(@RequestParam(required = false) String tallerId,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String fecha,
            @RequestParam(required = false) String fechaLimite,
            @RequestParam(required = false) String cupo,
            Model model, RedirectAttributes redirect) {
        try {
            Long id = Fechas.leerTaller(tallerId);
            LocalDate inicio = Fechas.leer(fecha, "La fecha de inicio");
            LocalDate limite = Fechas.leer(fechaLimite, "La fecha límite de inscripción");
            int valorCupo = Fechas.leerCupo(cupo);
            ediciones.editar(id, nombre, inicio, limite, valorCupo);
            redirect.addFlashAttribute("mensaje", "Taller actualizado.");
            return "redirect:/talleres/editar?tallerId=" + id;
        } catch (TallerException | InscripcionException ex) {
            model.addAttribute("formulario", FormularioEdicionTaller.conError(ediciones.editables(),
                    tallerId, nombre, fecha, fechaLimite, cupo, ex.getMessage()));
            return "editar/formulario";
        }
    }

    private static Long identificar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
