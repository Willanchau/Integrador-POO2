package edu.unam.talleres.controlador;

import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.servicio.TallerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/talleres")
public class TallerController {

    private final TallerService talleres;

    public TallerController(TallerService talleres) {
        this.talleres = talleres;
    }

    @GetMapping("/nuevo")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        FormularioAltaTaller formulario = FormularioAltaTaller.vacio();
        if (mensaje != null) {
            formulario = new FormularioAltaTaller("", "", "", "", null, mensaje.toString());
        }
        model.addAttribute("formulario", formulario);
        return "alta/formulario";
    }

    @PostMapping
    public String confirmar(@RequestParam String nombre, @RequestParam String fecha,
            @RequestParam String fechaLimite, @RequestParam String cupo, Model model, RedirectAttributes redirect) {
        try {
            talleres.darDeAlta(nombre, Fechas.leer(fecha, "La fecha de inicio"),
                    Fechas.leer(fechaLimite, "La fecha límite de inscripción"), Fechas.leerCupo(cupo));
            redirect.addFlashAttribute("mensaje", "Taller dado de alta.");
            return "redirect:/talleres/nuevo";
        } catch (TallerException ex) {
            model.addAttribute("formulario",
                    FormularioAltaTaller.conError(nombre, fecha, fechaLimite, cupo, ex.getMessage()));
            return "alta/formulario";
        }
    }
}
