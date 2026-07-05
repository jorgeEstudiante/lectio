package duoc.cl.lector.controller;

import duoc.cl.lector.service.SesionLecturaService;
import duoc.cl.lector.service.ProcesadorLibroService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class LibroController {

    private final SesionLecturaService sesion;
    private final ProcesadorLibroService procesador;

    public LibroController(SesionLecturaService sesion, ProcesadorLibroService procesador) {
        this.sesion = sesion;
        this.procesador = procesador;
    }

    @GetMapping("/")
    public String index(Model model) {
        if (sesion.getLibro() != null) {
            model.addAllAttributes(sesion.getEstado());
            return "lectura";
        }
        return "index";
    }

    @PostMapping("/cargar")
    public String cargar(@RequestParam("archivo") MultipartFile archivo, Model model) {
        try {
            if (archivo.isEmpty()) {
                model.addAttribute("error", "Selecciona un archivo EPUB o PDF");
                return "index";
            }
            var libro = procesador.procesar(archivo);
            sesion.cargarLibro(libro);
            model.addAllAttributes(sesion.getEstado());
            return "lectura";
        } catch (Exception e) {
            model.addAttribute("error", "Error al procesar: " + e.getMessage());
            return "index";
        }
    }
}
