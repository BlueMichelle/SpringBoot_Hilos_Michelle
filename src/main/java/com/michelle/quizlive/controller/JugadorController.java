package com.michelle.quizlive.controller;

import com.michelle.quizlive.model.*;
import com.michelle.quizlive.service.JuegoService;
import com.michelle.quizlive.service.SalaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class JugadorController {

    private final SalaService salaService;
    private final JuegoService juegoService;

    public JugadorController(SalaService salaService, JuegoService juegoService) {
        this.salaService = salaService;
        this.juegoService = juegoService;
    }

    @GetMapping("/unirse")
    public String formularioUnirse() {
        return "salas/unirse";
    }

    @PostMapping("/unirse")
    public String unirse(@RequestParam String pin,
                         @RequestParam String nombre,
                         HttpSession session,
                         Model model) {
        try {
            Sala sala = salaService.obtenerPorPin(pin);

            if (sala.getEstado() != EstadoSala.ESPERANDO) {
                throw new RuntimeException("La sala no admite jugadores ahora");
            }

            Jugador existente = obtenerJugadorSesion(session);
            if (existente != null && !existente.getSala().getId().equals(sala.getId())) {
                if (existente.getSala().getEstado() == EstadoSala.FINALIZADA) {
                    session.removeAttribute("jugadorId");
                } else {
                    throw new RuntimeException("Ya estás en otra sala");
                }
            }

            Jugador jugador = juegoService.unirseASala(sala, nombre, 15);
            session.setAttribute("jugadorId", jugador.getId());

            return "redirect:/jugar/" + sala.getPin();
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("pin", pin);
            model.addAttribute("nombre", nombre);
            return "salas/unirse";
        }
    }

    @GetMapping("/jugar/{pin}")
    public String jugar(@PathVariable String pin, HttpSession session, Model model) {
        Sala sala;
        try {
            sala = salaService.obtenerPorPin(pin);
        } catch (RuntimeException ex) {
            return "redirect:/unirse";
        }

        Jugador jugador = obtenerJugadorSesion(session);
        if (jugador == null || !jugador.getSala().getId().equals(sala.getId())) {
            return "redirect:/unirse";
        }

        juegoService.actualizarUltimaVez(jugador);
        model.addAttribute("sala", sala);
        model.addAttribute("jugador", jugador);

        if (sala.getEstado() == EstadoSala.ESPERANDO) {
            return "salas/jugar";
        }

        if (sala.getEstado() == EstadoSala.FINALIZADA) {
            model.addAttribute("ranking", juegoService.obtenerRanking(sala));
            return "salas/resultados";
        }

        SalaPregunta sp = juegoService.obtenerSalaPreguntaActual(sala);
        boolean yaRespondio = juegoService.yaRespondio(jugador, sp);
        long segundosRestantes = juegoService.segundosRestantes(sala);
        long segundosRestantesResultados = juegoService.segundosRestantesResultados(sala);
        Respuesta resp = juegoService.obtenerRespuesta(jugador, sp);
        boolean correcta = resp != null && resp.isCorrecta();

        model.addAttribute("sp", sp);
        model.addAttribute("segundosRestantes", segundosRestantes);
        model.addAttribute("segundosRestantesResultados", segundosRestantesResultados);
        model.addAttribute("yaRespondio", yaRespondio);
        model.addAttribute("puntuacion", jugador.getPuntuacion());
        model.addAttribute("posicion", juegoService.obtenerPosicion(sala, jugador));
        model.addAttribute("correcta", correcta);
        model.addAttribute("fase", sala.getFase() == null ? FaseSala.PREGUNTA : sala.getFase());

        return "salas/jugar";
    }

    @PostMapping("/jugar/{pin}/salir")
    public String salir(@PathVariable String pin, HttpSession session) {
        Sala sala;
        try {
            sala = salaService.obtenerPorPin(pin);
        } catch (RuntimeException ex) {
            session.removeAttribute("jugadorId");
            return "redirect:/unirse";
        }

        Jugador jugador = obtenerJugadorSesion(session);
        if (jugador != null && jugador.getSala().getId().equals(sala.getId())) {
            if (sala.getEstado() == EstadoSala.ESPERANDO) {
                juegoService.eliminarJugador(jugador);
            }
        }

        session.removeAttribute("jugadorId");
        return "redirect:/unirse";
    }

    @PostMapping("/jugar/{pin}/responder")
    public String responder(@PathVariable String pin,
                            @RequestParam String opcion,
                            HttpSession session,
                            Model model) {
        Sala sala = salaService.obtenerPorPin(pin);

        Jugador jugador = obtenerJugadorSesion(session);
        if (jugador == null || !jugador.getSala().getId().equals(sala.getId())) {
            return "redirect:/unirse";
        }

        try {
            juegoService.enviarRespuesta(jugador, sala, opcion);
            return "redirect:/jugar/" + pin;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            return "redirect:/jugar/" + pin;
        }
    }

    @GetMapping("/jugar/{pin}/estado")
    @ResponseBody
    public Map<String, Object> estadoJuego(@PathVariable String pin, HttpSession session) {
        Sala sala;
        try {
            sala = salaService.obtenerPorPin(pin);
        } catch (RuntimeException ex) {
            return Map.of("error", "room_closed");
        }

        Jugador jugador = obtenerJugadorSesion(session);
        if (jugador == null || !jugador.getSala().getId().equals(sala.getId())) {
            return Map.of("error", "unauthorized");
        }

        juegoService.actualizarUltimaVez(jugador);
        juegoService.finalizarSiNoHayJugadoresActivos(sala, 15);

        Map<String, Object> out = new HashMap<>();
        out.put("state", sala.getEstado().name());
        out.put("phase", sala.getFase() == null ? FaseSala.PREGUNTA.name() : sala.getFase().name());
        
        boolean avanceManual = sala.getModoAvance() == null || sala.getModoAvance() == ModoAvance.MANUAL;
        if (!avanceManual || (sala.getFase() != null && sala.getFase() == FaseSala.RESULTADOS)) {
            out.put("score", jugador.getPuntuacion());
            out.put("position", juegoService.obtenerPosicion(sala, jugador));
        }
        out.put("advanceMode", sala.getModoAvance() == null ? "AUTOMATICO" : sala.getModoAvance().name());

        if (sala.getEstado() == EstadoSala.JUGANDO && sala.getFase() == FaseSala.PREGUNTA) {
            SalaPregunta sp = juegoService.obtenerSalaPreguntaActual(sala);
            out.put("secondsLeft", juegoService.segundosRestantes(sala));
            if (sala.getPreguntaIniciadaEn() != null) {
                long endMs = sala.getPreguntaIniciadaEn()
                        .plusSeconds(sala.getTiempoPorPregunta())
                        .atZone(java.time.ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli();
                out.put("questionEndsAt", endMs);
                out.put("serverNow", System.currentTimeMillis());
            }
            out.put("alreadyAnswered", juegoService.yaRespondio(jugador, sp));
            
            Map<String, String> q = new HashMap<>();
            q.put("statement", sp.getPregunta().getEnunciado());
            q.put("optionA", sp.getPregunta().getOpcionA());
            q.put("optionB", sp.getPregunta().getOpcionB());
            q.put("optionC", sp.getPregunta().getOpcionC());
            q.put("optionD", sp.getPregunta().getOpcionD());
            out.put("question", q);
        }

        if (sala.getEstado() == EstadoSala.JUGANDO && sala.getFase() == FaseSala.RESULTADOS) {
            SalaPregunta sp = juegoService.obtenerSalaPreguntaActual(sala);
            Respuesta resp = juegoService.obtenerRespuesta(jugador, sp);
            boolean respondida = resp != null;
            boolean correcta = respondida && resp.isCorrecta();
            out.put("resultSecondsLeft", juegoService.segundosRestantesResultados(sala));
            out.put("answered", respondida);
            out.put("correct", correcta);
            out.put("statement", sp.getPregunta().getEnunciado());
        }

        return out;
    }

    private Jugador obtenerJugadorSesion(HttpSession session) {
        Object id = session.getAttribute("jugadorId");
        if (id == null) return null;
        try {
            return juegoService.obtenerJugadorPorId((Long) id);
        } catch (RuntimeException ex) {
            session.removeAttribute("jugadorId");
            return null;
        }
    }
}