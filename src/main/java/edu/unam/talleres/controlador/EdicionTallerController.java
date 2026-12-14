package edu.unam.talleres.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import edu.unam.talleres.dto.FormularioEdicion;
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
@RequestMapping("/talleres")
public class EdicionTallerController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final EdicionTallerService ediciones;

    public EdicionTallerController(EdicionTallerService ediciones) {
        this.ediciones = ediciones;
    }

    @GetMapping("/editar")
    public String formulario(@RequestParam(required = false) Long tallerId, Model model) {
        Object mensaje = model.getAttribute("mensaje");
        // UC-006 A1: si ningún taller admite correcciones, la pantalla lo informa.
        if (tallerId == null) {
            model.addAttribute("formulario",
                    FormularioEdicion.seleccion(ediciones.editables(), null, texto(mensaje)));
            return "editar/formulario";
        }
        return ediciones.taller(tallerId)
                .map(taller -> {
                    model.addAttribute("formulario", new FormularioEdicion(ediciones.editables(),
                            tallerId.toString(), taller.nombre(), FORMATO_FECHA.format(taller.fecha()),
                            FORMATO_FECHA.format(taller.fechaLimite()), Integer.toString(taller.cupo()), true,
                            null, texto(mensaje)));
                    return "editar/formulario";
                })
                // BR-003: un taller que no se puede editar no se ofrece para editar.
                .orElse("redirect:/talleres/editar");
    }

    @PostMapping("/editar")
    public String confirmar(@RequestParam(required = false) String tallerId,
            @RequestParam(defaultValue = "") String nombre, @RequestParam(defaultValue = "") String fecha,
            @RequestParam(defaultValue = "") String fechaLimite, @RequestParam(defaultValue = "") String cupo,
            Model model, RedirectAttributes redirect) {
        try {
            ediciones.editar(taller(tallerId), nombre, fecha(fecha, "La fecha de inicio"),
                    fecha(fechaLimite, "La fecha límite de inscripción"), cupo(cupo));
            redirect.addFlashAttribute("mensaje", "Taller editado.");
            return "redirect:/talleres/editar";
        } catch (TallerException ex) {
            // UC-006 A2 y A3: se informa el dato inválido y se conservan los datos ingresados.
            model.addAttribute("formulario", FormularioEdicion.conError(ediciones.editables(), tallerId, nombre,
                    fecha, fechaLimite, cupo, ex.getMessage()));
            return "editar/formulario";
        } catch (InscripcionException ex) {
            // UC-006 A4 y A5: la edición no se guarda y se vuelve a la selección del taller.
            model.addAttribute("formulario",
                    FormularioEdicion.seleccion(ediciones.editables(), ex.getMessage(), null));
            return "editar/formulario";
        }
    }

    private LocalDate fecha(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new TallerException(campo + " es obligatoria.");
        }
        try {
            return LocalDate.parse(texto.strip(), FORMATO_FECHA);
        } catch (DateTimeParseException ex) {
            throw new TallerException(campo + " se carga con formato dd/mm/aaaa.");
        }
    }

    private int cupo(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new TallerException("El cupo es obligatorio.");
        }
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException ex) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
    }

    private Long taller(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new InscripcionException("El taller es obligatorio.");
        }
    }

    private String texto(Object mensaje) {
        return mensaje == null ? null : mensaje.toString();
    }
}
