package com.michelle.quizlive.controller;

import com.michelle.quizlive.model.*;
import com.michelle.quizlive.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/salas")
public class SalaController {

    private final SalaService salaService;
    private final ColeccionService coleccionService;
    private final AnfitrionActualService anfitrionActualService;
    private final JuegoService juegoService;

    public SalaController(SalaService salaService, ColeccionService coleccionService,
                          AnfitrionActualService anfitrionActualService, JuegoService juegoService) {
        this.salaService = salaService;
        this.coleccionService = coleccionService;
        this.anfitrionActualService = anfitrionActualService;
        this.juegoService = juegoService;
    }

    private Anfitrion yo() {
        return anfitrionActualService.obtenerAnfitrionActual();
    }

    @GetMapping
    public String listar(Model model) {
        List<Sala> salas = salaService.misSalas(yo());
        for (Sala sala : salas) {
            if (sala.getEstado() == EstadoSala.JUGANDO) {
                juegoService.finalizarSiNoHayJugadoresActivos(sala, 15);
            }
        }
        model.addAttribute("salas", salas);
        return "salas/lista";
    }

    @GetMapping("/nueva")
    public String formularioNueva(Model model) {
        List<Coleccion> mias = coleccionService.obtenerColeccionesPorAnfitrion(yo());
        List<Coleccion> usables = mias.stream()
                .filter(coleccionService::puedeUsarseEnSala)
                .collect(Collectors.toList());

        model.addAttribute("colecciones", usables);
        model.addAttribute("cantidadPreguntas", 10);
        model.addAttribute("tiempoPorPregunta", 15);
        model.addAttribute("modoSeleccion", ModoSeleccion.MANUAL);
        model.addAttribute("modoAvance", ModoAvance.AUTOMATICO);

        return "salas/nueva";
    }

    @PostMapping
    public String crear(@RequestParam Long coleccionId,
                        @RequestParam int cantidadPreguntas,
                        @RequestParam int tiempoPorPregunta,
                        @RequestParam ModoSeleccion modoSeleccion,
                        @RequestParam ModoAvance modoAvance,
                        Model model) {
        try {
            Coleccion coleccion = coleccionService.obtenerMiColeccionPorId(yo(), coleccionId);
            Sala sala = salaService.crearSala(yo(), coleccion, cantidadPreguntas, tiempoPorPregunta, modoSeleccion, modoAvance);

            if (modoSeleccion == ModoSeleccion.MANUAL) {
                return "redirect:/salas/" + sala.getId() + "/seleccionar";
            }
            return "redirect:/salas/" + sala.getId();

        } catch (RuntimeException ex) {
            List<Coleccion> mias = coleccionService.obtenerColeccionesPorAnfitrion(yo());
            List<Coleccion> usables = mias.stream().filter(coleccionService::puedeUsarseEnSala).collect(Collectors.toList());

            model.addAttribute("colecciones", usables);
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("coleccionId", coleccionId);
            model.addAttribute("cantidadPreguntas", cantidadPreguntas);
            model.addAttribute("tiempoPorPregunta", tiempoPorPregunta);
            model.addAttribute("modoSeleccion", modoSeleccion);
            model.addAttribute("modoAvance", modoAvance);

            return "salas/nueva";
        }
    }

    @GetMapping("/{id}/seleccionar")
    public String formularioSeleccionar(@PathVariable Long id, Model model) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        model.addAttribute("sala", sala);
        model.addAttribute("coleccion", sala.getColeccion());
        model.addAttribute("preguntas", sala.getColeccion().getPreguntas());
        model.addAttribute("cantidadSeleccionada", sala.getCantidadPreguntas());
        return "salas/seleccionar";
    }

    @PostMapping("/{id}/seleccionar")
    public String guardarSeleccion(@PathVariable Long id,
                                   @RequestParam(name = "preguntaIds", required = false) List<Long> preguntaIds,
                                   Model model) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        try {
            salaService.asignarPreguntasManuales(yo(), id, preguntaIds);
            return "redirect:/salas/" + id;
        } catch (RuntimeException ex) {
            model.addAttribute("sala", sala);
            model.addAttribute("coleccion", sala.getColeccion());
            model.addAttribute("preguntas", sala.getColeccion().getPreguntas());
            model.addAttribute("cantidadSeleccionada", sala.getCantidadPreguntas());
            model.addAttribute("error", ex.getMessage());
            return "salas/seleccionar";
        }
    }

    @GetMapping("/{id}")
    public String lobby(@PathVariable Long id, Model model) {
        Sala sala;
        try {
            sala = salaService.obtenerMiSalaPorId(yo(), id);
        } catch (RuntimeException ex) {
            return "redirect:/salas";
        }

        long segundosRestantes = 0;
        long expiraEnMs = 0;

        if (sala.getEstado() == EstadoSala.ESPERANDO) {
            LocalDateTime expiraEn = sala.getUltimaActividad().plusMinutes(10);
            segundosRestantes = Duration.between(LocalDateTime.now(), expiraEn).getSeconds();
            if (segundosRestantes < 0) segundosRestantes = 0;
            expiraEnMs = expiraEn.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

            if (segundosRestantes == 0) {
                salaService.expirarSalaAhora(yo(), id);
                return "redirect:/salas";
            }
        }

        boolean tieneSeleccion = false;
        try {
            tieneSeleccion = salaService.tieneSeleccion(sala);
            model.addAttribute("seleccion", salaService.obtenerSeleccion(sala));
        } catch (Exception ignored) {
            model.addAttribute("seleccion", List.of());
        }

        if (sala.getEstado() == EstadoSala.JUGANDO) {
            try {
                SalaPregunta sp = juegoService.obtenerSalaPreguntaActual(sala);
                model.addAttribute("preguntaActual", sp.getPregunta());
            } catch (Exception ignored) {
                model.addAttribute("preguntaActual", null);
            }
        }

        if (sala.getEstado() != EstadoSala.ESPERANDO) {
            model.addAttribute("ranking", juegoService.obtenerRanking(sala));
        } else {
            model.addAttribute("ranking", List.of());
        }

        // Estado de jugadores
        List<Map<String, String>> estadosJugadores = new ArrayList<>();
        List<Jugador> jugadoresRaw = juegoService.obtenerJugadores(sala);
        SalaPregunta sp = null;
        boolean tiempoAgotado = false;
        LocalDateTime limiteInactivo = LocalDateTime.now().minusSeconds(15);
        
        try {
            sp = juegoService.obtenerSalaPreguntaActual(sala);
            tiempoAgotado = juegoService.segundosRestantes(sala) == 0;
        } catch (Exception ignored) {}

        for (Jugador j : jugadoresRaw) {
            String estado = "blank";
            if (sala.getEstado() == EstadoSala.FINALIZADA) {
                estado = "finished";
            } else if (j.getUltimaVezVisto() != null && j.getUltimaVezVisto().isBefore(limiteInactivo)) {
                estado = "inactive";
            } else if (sp != null) {
                Respuesta r = juegoService.obtenerRespuesta(j, sp);
                if (r != null) {
                    estado = r.isCorrecta() ? "correct" : "wrong";
                } else if (tiempoAgotado) {
                    estado = "wrong";
                }
            }
            estadosJugadores.add(Map.of("name", j.getNombre(), "status", estado));
        }

        model.addAttribute("sala", sala);
        model.addAttribute("segundosRestantes", segundosRestantes);
        model.addAttribute("expiraEnMs", expiraEnMs);
        model.addAttribute("tieneSeleccion", tieneSeleccion);
        model.addAttribute("jugadores", estadosJugadores);

        return "salas/lobby";
    }

    @PostMapping("/{id}/iniciar")
    public String iniciar(@PathVariable Long id) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        try {
            juegoService.iniciarSala(sala);
            return "redirect:/salas/" + id;
        } catch (RuntimeException ex) {
            String msg = java.net.URLEncoder.encode(ex.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
            return "redirect:/salas/" + id + "?error=" + msg;
        }
    }

    @PostMapping("/{id}/siguiente")
    public String siguiente(@PathVariable Long id) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        juegoService.siguientePregunta(sala);
        return "redirect:/salas/" + id;
    }

    @PostMapping("/{id}/forzar")
    public String forzar(@PathVariable Long id) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        juegoService.forzarFinPregunta(sala);
        return "redirect:/salas/" + id;
    }

    @PostMapping("/{id}/detener")
    public String detener(@PathVariable Long id) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        juegoService.detenerSala(sala);
        return "redirect:/salas/" + id;
    }

    @GetMapping("/{id}/resultados")
    public String resultados(@PathVariable Long id, Model model) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        model.addAttribute("sala", sala);
        model.addAttribute("ranking", juegoService.obtenerRanking(sala));
        return "salas/resultados";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id) {
        salaService.eliminarMiSala(yo(), id);
        return "redirect:/salas";
    }

    @PostMapping("/eliminar-todas")
    public String eliminarTodas() {
        salaService.eliminarTodasMisSalas(yo());
        return "redirect:/salas";
    }

    @GetMapping("/{id}/estado")
    @ResponseBody
    public Map<String, Object> estado(@PathVariable Long id) {
        Sala sala = salaService.obtenerMiSalaPorId(yo(), id);
        juegoService.finalizarSiNoHayJugadoresActivos(sala, 15);

        Map<String, Object> out = new HashMap<>();
        out.put("state", sala.getEstado().name());
        out.put("phase", sala.getFase() == null ? FaseSala.PREGUNTA.name() : sala.getFase().name());
        out.put("canShowResults", juegoService.puedeMostrarResultados(sala));
        out.put("advanceMode", sala.getModoAvance() == null ? "AUTOMATICO" : sala.getModoAvance().name());
        out.put("secondsLeft", salaService.segundosParaExpirar(sala));

        // Jugadores
        List<Map<String, String>> jugadoresOut = new ArrayList<>();
        List<Jugador> jugadoresRaw = juegoService.obtenerJugadores(sala);
        SalaPregunta spOut = null;
        boolean tiempoAgotadoOut = false;
        LocalDateTime limiteInactivoOut = LocalDateTime.now().minusSeconds(15);
        
        try {
            spOut = juegoService.obtenerSalaPreguntaActual(sala);
            tiempoAgotadoOut = juegoService.segundosRestantes(sala) == 0;
        } catch (Exception ignored) {}

        for (Jugador j : jugadoresRaw) {
            String estado = "blank";
            if (sala.getEstado() == EstadoSala.FINALIZADA) {
                estado = "finished";
            } else if (j.getUltimaVezVisto() != null && j.getUltimaVezVisto().isBefore(limiteInactivoOut)) {
                estado = "inactive";
            } else if (spOut != null) {
                Respuesta r = juegoService.obtenerRespuesta(j, spOut);
                if (r != null) {
                    estado = r.isCorrecta() ? "correct" : "wrong";
                } else if (tiempoAgotadoOut) {
                    estado = "wrong";
                }
            }
            jugadoresOut.add(Map.of("name", j.getNombre(), "status", estado));
        }
        out.put("players", jugadoresOut);

        if (sala.getEstado() != EstadoSala.ESPERANDO) {
            out.put("ranking", juegoService.obtenerRanking(sala).stream()
                    .map(j -> Map.of("name", j.getNombre(), "score", j.getPuntuacion()))
                    .toList());
        } else {
            out.put("ranking", List.of());
        }

        if (sala.getEstado() == EstadoSala.JUGANDO && sala.getFase() == FaseSala.PREGUNTA) {
            try {
                SalaPregunta sp = juegoService.obtenerSalaPreguntaActual(sala);
                out.put("questionSecondsLeft", juegoService.segundosRestantes(sala));
                if (sala.getPreguntaIniciadaEn() != null) {
                    long endMs = sala.getPreguntaIniciadaEn()
                            .plusSeconds(sala.getTiempoPorPregunta())
                            .atZone(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli();
                    out.put("questionEndsAt", endMs);
                    out.put("serverNow", System.currentTimeMillis());
                }
                Map<String, String> q = new HashMap<>();
                q.put("statement", sp.getPregunta().getEnunciado());
                q.put("correctOption", sp.getPregunta().getOpcionCorrecta());
                out.put("currentQuestion", q);
            } catch (Exception ignored) {
                out.put("currentQuestion", null);
            }
        }

        if (sala.getEstado() == EstadoSala.JUGANDO && sala.getFase() == FaseSala.RESULTADOS) {
            out.put("resultSecondsLeft", juegoService.segundosRestantesResultados(sala));
        }

        return out;
    }
} 