package com.michelle.quizlive.controller;

import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.model.Coleccion;
import com.michelle.quizlive.model.Pregunta;
import com.michelle.quizlive.service.ColeccionService;
import com.michelle.quizlive.service.PreguntaService;
import com.michelle.quizlive.service.AnfitrionActualService;
import com.michelle.quizlive.repository.PreguntaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/colecciones")
public class ColeccionController {

    private final ColeccionService coleccionService;
    private final AnfitrionActualService anfitrionActualService;
    private final PreguntaService preguntaService;
    private final PreguntaRepository preguntaRepository;

    public ColeccionController(ColeccionService coleccionService, 
                               AnfitrionActualService anfitrionActualService,
                               PreguntaService preguntaService,
                               PreguntaRepository preguntaRepository) {
        this.coleccionService = coleccionService;
        this.anfitrionActualService = anfitrionActualService;
        this.preguntaService = preguntaService;
        this.preguntaRepository = preguntaRepository;
    }

    private Anfitrion yo() {
        return anfitrionActualService.obtenerAnfitrionActual();
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("colecciones", coleccionService.obtenerColeccionesPorAnfitrion(yo()));
        return "colecciones/lista";
    }

    @PostMapping
    public String crear(@RequestParam String nombre,
                        @RequestParam(required = false) String descripcion,
                        Model model) {
        try {
            coleccionService.crearColeccion(nombre, descripcion, yo());
            return "redirect:/colecciones";
        } catch (RuntimeException ex) {
            model.addAttribute("colecciones", coleccionService.obtenerColeccionesPorAnfitrion(yo()));
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("descripcion", descripcion);
            return "colecciones/lista";
        }
    }

    @GetMapping("/{id}")
    public String detalles(@PathVariable Long id, Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), id);
        model.addAttribute("coleccion", coleccion);
        model.addAttribute("preguntas", coleccion.getPreguntas());
        model.addAttribute("usable", coleccionService.puedeUsarseEnSala(coleccion));
        return "colecciones/detalles";
    }

    @GetMapping("/{id}/editar")
    public String formularioEditar(@PathVariable Long id, Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), id);
        model.addAttribute("coleccion", coleccion);
        return "colecciones/editar";
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         @RequestParam String nombre,
                         @RequestParam(required = false) String descripcion,
                         Model model) {
        try {
            coleccionService.actualizarColeccion(yo(), id, nombre, descripcion);
            return "redirect:/colecciones";
        } catch (RuntimeException ex) {
            Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), id);
            model.addAttribute("coleccion", coleccion);
            model.addAttribute("error", ex.getMessage());
            return "colecciones/editar";
        }
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Model model) {
        try {
            coleccionService.eliminarColeccion(yo(), id);
            return "redirect:/colecciones";
        } catch (RuntimeException ex) {
            model.addAttribute("colecciones", coleccionService.obtenerColeccionesPorAnfitrion(yo()));
            model.addAttribute("error", ex.getMessage());
            return "colecciones/lista";
        }
    }

    // --- PREGUNTAS ---

    @GetMapping("/{cid}/preguntas/nueva")
    public String formularioNuevaPregunta(@PathVariable Long cid, Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), cid);
        model.addAttribute("coleccion", coleccion);
        return "preguntas/nueva";
    }

    @PostMapping("/{cid}/preguntas")
    public String crearPregunta(@PathVariable Long cid,
                                @RequestParam String enunciado,
                                @RequestParam String opcionA,
                                @RequestParam String opcionB,
                                @RequestParam String opcionC,
                                @RequestParam String opcionD,
                                @RequestParam String opcionCorrecta,
                                Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), cid);
        try {
            preguntaService.crear(coleccion, enunciado, opcionA, opcionB, opcionC, opcionD, opcionCorrecta);
            return "redirect:/colecciones/" + cid;
        } catch (RuntimeException ex) {
            model.addAttribute("coleccion", coleccion);
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("enunciado", enunciado);
            model.addAttribute("opcionA", opcionA);
            model.addAttribute("opcionB", opcionB);
            model.addAttribute("opcionC", opcionC);
            model.addAttribute("opcionD", opcionD);
            model.addAttribute("opcionCorrecta", opcionCorrecta);
            return "preguntas/nueva";
        }
    }

    @GetMapping("/{cid}/preguntas/{pid}/editar")
    public String formularioEditarPregunta(@PathVariable Long cid, @PathVariable Long pid, Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), cid);
        Pregunta p = preguntaRepository.findById(pid)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada"));
        if (!p.getColeccion().getId().equals(coleccion.getId())) {
            throw new RuntimeException("La pregunta no pertenece a esta colección");
        }
        model.addAttribute("coleccion", coleccion);
        model.addAttribute("p", p);
        return "preguntas/editar";
    }

    @PostMapping("/{cid}/preguntas/{pid}/editar")
    public String editarPregunta(@PathVariable Long cid, @PathVariable Long pid,
                                 @RequestParam String enunciado,
                                 @RequestParam String opcionA,
                                 @RequestParam String opcionB,
                                 @RequestParam String opcionC,
                                 @RequestParam String opcionD,
                                 @RequestParam String opcionCorrecta,
                                 Model model) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), cid);
        Pregunta p = preguntaRepository.findById(pid)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada"));
        if (!p.getColeccion().getId().equals(coleccion.getId())) {
            throw new RuntimeException("La pregunta no pertenece a esta colección");
        }
        try {
            preguntaService.actualizar(p, enunciado, opcionA, opcionB, opcionC, opcionD, opcionCorrecta);
            return "redirect:/colecciones/" + cid;
        } catch (RuntimeException ex) {
            model.addAttribute("coleccion", coleccion);
            model.addAttribute("p", p);
            model.addAttribute("error", ex.getMessage());
            return "preguntas/editar";
        }
    }

    @PostMapping("/{cid}/preguntas/{pid}/eliminar")
    public String eliminarPregunta(@PathVariable Long cid, @PathVariable Long pid) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), cid);
        Pregunta p = preguntaRepository.findById(pid)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada"));
        if (!p.getColeccion().getId().equals(coleccion.getId())) {
            throw new RuntimeException("La pregunta no pertenece a esta colección");
        }
        preguntaService.eliminar(p);
        return "redirect:/colecciones/" + cid;
    }

    @PostMapping("/{id}/preguntas/demo")
    public String generarDemo(@PathVariable Long id) {
        Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), id);
        int actual = (coleccion.getPreguntas() == null) ? 0 : coleccion.getPreguntas().size();
        int necesarias = Math.max(0, 20 - actual);
        if (necesarias > 0) {
            preguntaService.generarPreguntasDemo(coleccion, necesarias);
        }
        return "redirect:/colecciones/" + id;
    }
}
