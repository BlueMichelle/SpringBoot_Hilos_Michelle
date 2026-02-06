package com.michelle.quizlive.service;



import com.michelle.quizlive.model.*;
import com.michelle.quizlive.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class SalaService {

    private final SalaRepository salaRepository;
    private final SalaPreguntaRepository salaPreguntaRepository;
    private final JugadorRepository jugadorRepository;
    private final RespuestaRepository respuestaRepository;
    private final SecureRandom random = new SecureRandom();

    public SalaService(SalaRepository salaRepository,
                       SalaPreguntaRepository salaPreguntaRepository,
                       JugadorRepository jugadorRepository,
                       RespuestaRepository respuestaRepository) {
        this.salaRepository = salaRepository;
        this.salaPreguntaRepository = salaPreguntaRepository;
        this.jugadorRepository = jugadorRepository;
        this.respuestaRepository = respuestaRepository;
    }

    public List<Sala> misSalas(Anfitrion anfitrion) {
        return salaRepository.findByAnfitrion(anfitrion);
    }

    public Sala obtenerPorPin(String pin) {
        return salaRepository.findByPin(pin)
                .orElseThrow(() -> new RuntimeException("PIN no válido"));
    }

    public Sala crearSala(Anfitrion anfitrion, Coleccion coleccion, int cantidadPreguntas, 
                          int tiempoPorPregunta, ModoSeleccion modo, ModoAvance modoAvance) {
        if (anfitrion == null) throw new RuntimeException("Anfitrión obligatorio");
        if (coleccion == null) throw new RuntimeException("Colección obligatoria");

        int total = (coleccion.getPreguntas() == null) ? 0 : coleccion.getPreguntas().size();
        if (total < 20) {
            throw new RuntimeException("La colección debe tener al menos 20 preguntas");
        }
        if (cantidadPreguntas < 1 || cantidadPreguntas > total) {
            throw new RuntimeException("Número de preguntas inválido (1.." + total + ")");
        }
        if (tiempoPorPregunta < 5 || tiempoPorPregunta > 120) {
            throw new RuntimeException("Tiempo por pregunta inválido (5..120 segundos)");
        }

        if (modo == null) modo = ModoSeleccion.MANUAL;
        if (modoAvance == null) modoAvance = ModoAvance.AUTOMATICO;

        Sala sala = new Sala();
        sala.setAnfitrion(anfitrion);
        sala.setColeccion(coleccion);
        sala.setCantidadPreguntas(cantidadPreguntas);
        sala.setTiempoPorPregunta(tiempoPorPregunta);
        sala.setModoSeleccion(modo);
        sala.setModoAvance(modoAvance);
        sala.setEstado(EstadoSala.ESPERANDO);
        sala.setPin(generarPinUnico());
        sala.setIndicePreguntaActual(0);

        Sala guardada = salaRepository.save(sala);

        if (modo == ModoSeleccion.ALEATORIO) {
            asignarPreguntasAleatorias(guardada);
        }

        return guardada;
    }

    public Sala obtenerMiSalaPorId(Anfitrion anfitrion, Long salaId) {
        Sala sala = salaRepository.findById(salaId)
                .orElseThrow(() -> new RuntimeException("Sala no encontrada"));

        if (!sala.getAnfitrion().getId().equals(anfitrion.getId())) {
            throw new RuntimeException("No tienes permiso para acceder a esta sala");
        }
        return sala;
    }

    private String generarPinUnico() {
        for (int i = 0; i < 20; i++) {
            String pin = String.valueOf(100000 + random.nextInt(900000));
            if (!salaRepository.existsByPin(pin)) return pin;
        }
        throw new RuntimeException("No se pudo generar un PIN único");
    }

    @Transactional
    public void asignarPreguntasManuales(Anfitrion anfitrion, Long salaId, List<Long> preguntaIdsEnOrden) {
        Sala sala = obtenerMiSalaPorId(anfitrion, salaId);

        if (preguntaIdsEnOrden == null || preguntaIdsEnOrden.size() != sala.getCantidadPreguntas()) {
            throw new RuntimeException("Debes seleccionar exactamente " + sala.getCantidadPreguntas() + " preguntas");
        }

        salaPreguntaRepository.deleteBySala(sala);

        for (int i = 0; i < preguntaIdsEnOrden.size(); i++) {
            Long pid = preguntaIdsEnOrden.get(i);

            Pregunta p = sala.getColeccion().getPreguntas().stream()
                    .filter(pr -> pr.getId().equals(pid))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Pregunta no pertenece a la colección"));

            SalaPregunta sp = new SalaPregunta();
            sp.setSala(sala);
            sp.setPregunta(p);
            sp.setOrden(i + 1);

            salaPreguntaRepository.save(sp);
        }

        sala.setUltimaActividad(LocalDateTime.now());
        salaRepository.save(sala);
    }

    @Transactional
    public void asignarPreguntasAleatorias(Sala sala) {
        salaPreguntaRepository.deleteBySala(sala);

        List<Pregunta> todas = new ArrayList<>(sala.getColeccion().getPreguntas());
        Collections.shuffle(todas, random);

        for (int i = 0; i < sala.getCantidadPreguntas(); i++) {
            SalaPregunta sp = new SalaPregunta();
            sp.setSala(sala);
            sp.setPregunta(todas.get(i));
            sp.setOrden(i + 1);
            salaPreguntaRepository.save(sp);
        }

        sala.setUltimaActividad(LocalDateTime.now());
        salaRepository.save(sala);
    }

    public boolean tieneSeleccion(Sala sala) {
        return salaPreguntaRepository.countBySala(sala) == sala.getCantidadPreguntas();
    }

    public List<SalaPregunta> obtenerSeleccion(Sala sala) {
        return salaPreguntaRepository.findBySalaOrderByOrdenAsc(sala);
    }

    @Transactional
    public void eliminarMiSala(Anfitrion anfitrion, Long salaId) {
        Sala sala = obtenerMiSalaPorId(anfitrion, salaId);
        respuestaRepository.deleteBySalaPreguntaSala(sala);
        jugadorRepository.deleteBySala(sala);
        salaPreguntaRepository.deleteBySala(sala);
        salaRepository.delete(sala);
    }

    @Transactional
    public void eliminarTodasMisSalas(Anfitrion anfitrion) {
        List<Sala> salas = salaRepository.findByAnfitrion(anfitrion);
        for (Sala sala : salas) {
            respuestaRepository.deleteBySalaPreguntaSala(sala);
            jugadorRepository.deleteBySala(sala);
            salaPreguntaRepository.deleteBySala(sala);
            salaRepository.delete(sala);
        }
    }

    @Transactional
    public void expirarSalaAhora(Anfitrion anfitrion, Long salaId) {
        Sala sala = obtenerMiSalaPorId(anfitrion, salaId);
        if (sala.getEstado() == EstadoSala.ESPERANDO) {
            salaPreguntaRepository.deleteBySala(sala);
            salaRepository.delete(sala);
        }
    }

    public long segundosParaExpirar(Sala sala) {
        if (sala.getEstado() != EstadoSala.ESPERANDO) return 0;
        LocalDateTime expiraEn = sala.getUltimaActividad().plusMinutes(10);
        long segundos = Duration.between(LocalDateTime.now(), expiraEn).getSeconds();
        return Math.max(0, segundos);
    }
}
