package duoc.cl.lector.controller;

import duoc.cl.lector.service.SesionLecturaService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
@RequestMapping("/lectura")
public class LecturaController {

    private final SesionLecturaService sesion;

    public LecturaController(SesionLecturaService sesion) {
        this.sesion = sesion;
    }

    @PostMapping("/navegar")
    public String navegar(@RequestParam("accion") String accion,
                          @RequestParam(value = "indice", required = false) Integer indice,
                          @RequestParam(value = "capitulo", required = false) Integer capitulo,
                          Model model) {
        switch (accion) {
            case "anterior" -> sesion.anterior();
            case "siguiente" -> sesion.siguiente();
            case "ir" -> { if (indice != null) sesion.irAOracion(indice); }
            case "aleatorio" -> sesion.irAOracionAleatoria();
            case "capitulo" -> { if (capitulo != null) sesion.irACapitulo(capitulo); }
        }
        model.addAllAttributes(sesion.getEstado());
        return "lectura";
    }

    @PostMapping("/buscar")
    public String buscar(@RequestParam("q") String query, Model model) {
        sesion.buscar(query);
        model.addAllAttributes(sesion.getEstado());
        if (!query.isBlank()) {
            model.addAttribute("query", query);
        }
        return "lectura";
    }

    @PostMapping("/resultado-busqueda")
    public String irAResultadoBusqueda(@RequestParam("dir") String dir, Model model) {
        var estadoAnterior = sesion.getEstado();
        @SuppressWarnings("unchecked")
        var resultados = (List<Integer>) estadoAnterior.getOrDefault("resultadosBusqueda", Collections.emptyList());
        if (resultados.isEmpty()) {
            model.addAllAttributes(sesion.getEstado());
            return "lectura";
        }
        int idx = (int) estadoAnterior.getOrDefault("resultadoBusquedaIdx", 1);
        idx = "siguiente".equals(dir) ? idx + 1 : idx - 1;
        sesion.irAResultadoBusqueda(idx - 1);
        model.addAllAttributes(sesion.getEstado());
        return "lectura";
    }

    @GetMapping("/estado")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> estado() {
        return ResponseEntity.ok(sesion.getEstado());
    }

    @PostMapping("/limpiar")
    public String limpiar() {
        sesion.limpiar();
        return "redirect:/";
    }
}
