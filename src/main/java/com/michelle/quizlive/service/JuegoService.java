package com.michelle.quizlive.service;

import com.michelle.quizlive.model.*;
import com.michelle.quizlive.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class JuegoService {

    private static final int SEGUNDOS_RESULTADOS = 3;
    private static final Logger logger = LoggerFactory.getLogger(JuegoService.class);

    private final JugadorRepository jugadorRepository;
    private final RespuestaRepository respuestaRepository;
    private final SalaPreguntaRepository salaPreguntaRepository;
    private final SalaRepository salaRepository;

    private final ConcurrentHashMap<String, SalaRuntime> runtimes = new ConcurrentHashMap<>();
    private final ExecutorService poolRespuestas = Executors.newFixedThreadPool(8, new FabricaHilos("pool-respuestas"));

    public JuegoService(JugadorRepository jugadorRepository,
                        RespuestaRepository respuestaRepository,
                        SalaPreguntaRepository salaPreguntaRepository,
                        SalaRepository salaRepository) {
        this.jugadorRepository = jugadorRepository;
        this.respuestaRepository = respuestaRepository;
        this.salaPreguntaRepository = salaPreguntaRepository;
        this.salaRepository = salaRepository;
    }

    public Jugador obtenerJugadorPorId(Long id) {
        return jugadorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
    }

    public List<Jugador> obtenerJugadores(Sala sala) {
        return jugadorRepository.findBySalaOrderByUnidoEnAsc(sala);
    }

    public List<Jugador> obtenerRanking(Sala sala) {
        return jugadorRepository.findBySalaOrderByPuntuacionDescNombreAsc(sala);
    }

    public Jugador unirseASala(Sala sala, String nombre, int segundosReuso) {
        if (nombre == null || nombre.isBlank()) {
            throw new RuntimeException("Nombre obligatorio");
        }
        String limpio = nombre.trim();
        var existenteOpt = jugadorRepository.findBySalaAndNombre(sala, limpio);
        
        if (existenteOpt.isPresent()) {
            Jugador existente = existenteOpt.get();
            LocalDateTime limite = LocalDateTime.now().minusSeconds(segundosReuso);
            if (existente.getUltimaVezVisto() != null && existente.getUltimaVezVisto().isAfter(limite)) {
                throw new RuntimeException("Nombre duplicado en la sala");
            }
            existente.setUltimaVezVisto(LocalDateTime.now());
            return jugadorRepository.save(existente);
        }

        Jugador j = new Jugador();
        j.setSala(sala);
        j.setNombre(limpio);
        j.setPuntuacion(0);

        return jugadorRepository.save(j);
    }

    @Transactional
    public void actualizarUltimaVez(Jugador jugador) {
        jugador.setUltimaVezVisto(LocalDateTime.now());
        jugadorRepository.save(jugador);
    }

    @Transactional
    public void iniciarSala(Sala sala) {
        if (sala.getEstado() != EstadoSala.ESPERANDO) {
            throw new RuntimeException("La sala ya ha empezado");
        }
        long totalJugadores = jugadorRepository.countBySala(sala);
        if (totalJugadores == 0) {
            throw new RuntimeException("No puedes iniciar la sala sin jugadores");
        }
        long count = salaPreguntaRepository.countBySala(sala);
        if (count != sala.getCantidadPreguntas()) {
            throw new RuntimeException("Falta selección de preguntas");
        }

        sala.setEstado(EstadoSala.JUGANDO);
        sala.setIniciadaEn(LocalDateTime.now());
        sala.setIndicePreguntaActual(1);
        sala.setPreguntaIniciadaEn(LocalDateTime.now());
        sala.setFase(FaseSala.PREGUNTA);
        sala.setFaseIniciadaEn(LocalDateTime.now());
        salaRepository.save(sala);

        if (esAutomatico(sala)) {
            programarTemporizadorPregunta(sala);
        } else {
            runtime(sala).preguntaAbierta.set(true);
        }
    }

    @Transactional
    public void siguientePregunta(Sala sala) {
        if (sala.getEstado() != EstadoSala.JUGANDO) return;

        if (sala.getFase() == FaseSala.PREGUNTA) {
            long totalJugadores = jugadorRepository.countBySala(sala);
            long totalRespuestas = respuestaRepository.countBySalaPregunta(obtenerSalaPreguntaActual(sala));
            long restante = segundosRestantes(sala);
            if (totalJugadores > 0 && totalRespuestas < totalJugadores && restante > 0) {
                return;
            }
            finalizarPregunta(sala);
            if (esAutomatico(sala)) {
                programarTemporizadorResultados(sala);
            }
            return;
        }

        int idx = sala.getIndicePreguntaActual() == null ? 0 : sala.getIndicePreguntaActual();
        if (idx >= sala.getCantidadPreguntas()) {
            sala.setEstado(EstadoSala.FINALIZADA);
            sala.setFinalizadaEn(LocalDateTime.now());
            salaRepository.save(sala);
            limpiarRuntime(sala);
            return;
        }

        sala.setIndicePreguntaActual(idx + 1);
        sala.setPreguntaIniciadaEn(LocalDateTime.now());
        sala.setFase(FaseSala.PREGUNTA);
        sala.setFaseIniciadaEn(LocalDateTime.now());
        salaRepository.save(sala);

        if (esAutomatico(sala)) {
            programarTemporizadorPregunta(sala);
        } else {
            runtime(sala).preguntaAbierta.set(true);
        }
    }

    @Transactional
    public void forzarFinPregunta(Sala sala) {
        if (sala.getEstado() != EstadoSala.JUGANDO) return;
        if (sala.getFase() != FaseSala.PREGUNTA) return;
        finalizarPregunta(sala);
        if (esAutomatico(sala)) {
            programarTemporizadorResultados(sala);
        }
    }

    @Transactional
    public void detenerSala(Sala sala) {
        if (sala.getEstado() == EstadoSala.FINALIZADA) return;
        sala.setEstado(EstadoSala.FINALIZADA);
        sala.setFinalizadaEn(LocalDateTime.now());
        salaRepository.save(sala);
        limpiarRuntime(sala);
    }

    public SalaPregunta obtenerSalaPreguntaActual(Sala sala) {
        int idx = sala.getIndicePreguntaActual() == null ? 0 : sala.getIndicePreguntaActual();
        return salaPreguntaRepository.findBySalaAndOrden(sala, idx)
                .orElseThrow(() -> new RuntimeException("Pregunta actual no encontrada"));
    }

    public boolean yaRespondio(Jugador jugador, SalaPregunta sp) {
        return respuestaRepository.existsByJugadorAndSalaPregunta(jugador, sp);
    }

    public long segundosRestantes(Sala sala) {
        if (sala.getFase() != FaseSala.PREGUNTA) return 0;
        if (sala.getPreguntaIniciadaEn() == null) return 0;
        try {
            SalaPregunta sp = obtenerSalaPreguntaActual(sala);
            if (todosRespondieron(sala, sp)) return 0;
        } catch (Exception ignored) {}
        
        LocalDateTime fin = sala.getPreguntaIniciadaEn().plusSeconds(sala.getTiempoPorPregunta());
        long segundos = Duration.between(LocalDateTime.now(), fin).getSeconds();
        return Math.max(0, segundos);
    }

    @Transactional
    public void finalizarSiNoHayJugadoresActivos(Sala sala, int segundosInactivo) {
        if (sala.getEstado() != EstadoSala.JUGANDO) return;
        LocalDateTime limite = LocalDateTime.now().minusSeconds(segundosInactivo);
        long activos = jugadorRepository.countBySalaAndUltimaVezVistoAfter(sala, limite);
        if (activos == 0) {
            detenerSala(sala);
        }
    }

    @Transactional
    public void finalizarPregunta(Sala sala) {
        if (sala.getEstado() != EstadoSala.JUGANDO) return;
        runtime(sala).preguntaAbierta.set(false);
        
        if (!esAutomatico(sala)) {
            try {
                SalaPregunta sp = obtenerSalaPreguntaActual(sala);
                List<Respuesta> respuestas = respuestaRepository.findBySalaPregunta(sp);
                for (Respuesta r : respuestas) {
                    if (r.isCorrecta()) {
                        Jugador j = r.getJugador();
                        j.setPuntuacion(j.getPuntuacion() + 1);
                        jugadorRepository.save(j);
                    }
                }
            } catch (Exception ignored) {}
        }
        
        sala.setFase(FaseSala.RESULTADOS);
        sala.setFaseIniciadaEn(LocalDateTime.now());
        salaRepository.save(sala);
    }

    public long segundosRestantesResultados(Sala sala) {
        if (sala.getFase() != FaseSala.RESULTADOS) return 0;
        if (sala.getFaseIniciadaEn() == null) return 0;
        long restante = SEGUNDOS_RESULTADOS - Duration.between(sala.getFaseIniciadaEn(), LocalDateTime.now()).getSeconds();
        return Math.max(0, restante);
    }

    public Respuesta obtenerRespuesta(Jugador jugador, SalaPregunta sp) {
        return respuestaRepository.findByJugadorAndSalaPregunta(jugador, sp).orElse(null);
    }

    public int obtenerPosicion(Sala sala, Jugador jugador) {
        List<Jugador> ranking = obtenerRanking(sala);
        for (int i = 0; i < ranking.size(); i++) {
            if (ranking.get(i).getId().equals(jugador.getId())) {
                return i + 1;
            }
        }
        return ranking.size();
    }

    @Transactional
    public void eliminarJugador(Jugador jugador) {
        jugadorRepository.delete(jugador);
    }

    @Transactional
    public void enviarRespuesta(Jugador jugador, Sala sala, String opcion) {
        SalaRuntime rt = runtime(sala);
        try {
            poolRespuestas.submit(() -> {
                String hilo = Thread.currentThread().getName();
                logger.info("[Sala {}] [{}] Respuesta recibida", sala.getPin(), hilo);
                
                synchronized (rt.bloqueo) {
                    if (sala.getEstado() != EstadoSala.JUGANDO) {
                        throw new RuntimeException("La sala no está en juego");
                    }
                    if (esAutomatico(sala) && !rt.preguntaAbierta.get()) {
                        throw new RuntimeException("Tiempo agotado");
                    }

                    SalaPregunta sp = obtenerSalaPreguntaActual(sala);
                    if (yaRespondio(jugador, sp)) {
                        throw new RuntimeException("Ya has respondido");
                    }
                    if (segundosRestantes(sala) <= 0) {
                        throw new RuntimeException("Tiempo agotado");
                    }

                    String opt = opcion == null ? "" : opcion.trim().toUpperCase();
                    if (!(opt.equals("A") || opt.equals("B") || opt.equals("C") || opt.equals("D"))) {
                        throw new RuntimeException("Opción inválida");
                    }

                    String clave = jugador.getId() + ":" + sp.getId();
                    if (rt.respondidas.putIfAbsent(clave, opt) != null) {
                        throw new RuntimeException("Ya has respondido");
                    }

                    Respuesta r = new Respuesta();
                    r.setJugador(jugador);
                    r.setSalaPregunta(sp);
                    r.setOpcionElegida(opt);

                    boolean correcta = sp.getPregunta().getOpcionCorrecta().equalsIgnoreCase(opt);
                    r.setCorrecta(correcta);

                    respuestaRepository.save(r);

                    if (correcta && esAutomatico(sala)) {
                        jugador.setPuntuacion(jugador.getPuntuacion() + 1);
                        jugadorRepository.save(jugador);
                        rt.puntuaciones.merge(jugador.getId(), 1, Integer::sum);
                    }

                    if (esAutomatico(sala) && todosRespondieron(sala, sp)) {
                        rt.cancelarTemporizadores();
                        finalizarPregunta(sala);
                        programarTemporizadorResultados(sala);
                    }

                    logger.info("[Sala {}] [{}] Respuesta procesada", sala.getPin(), hilo);
                }
            }).get();
        } catch (ExecutionException ex) {
            Throwable causa = ex.getCause();
            if (causa instanceof RuntimeException re) throw re;
            throw new RuntimeException("Error procesando respuesta");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrumpido");
        }
    }

    public boolean todosRespondieron(Sala sala, SalaPregunta sp) {
        long totalJugadores = jugadorRepository.countBySala(sala);
        long totalRespuestas = respuestaRepository.countBySalaPregunta(sp);
        return totalJugadores > 0 && totalRespuestas >= totalJugadores;
    }

    public boolean puedeMostrarResultados(Sala sala) {
        if (sala.getFase() != FaseSala.PREGUNTA) return false;
        try {
            SalaPregunta sp = obtenerSalaPreguntaActual(sala);
            return todosRespondieron(sala, sp) || segundosRestantes(sala) == 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private SalaRuntime runtime(Sala sala) {
        return runtimes.computeIfAbsent(sala.getPin(), SalaRuntime::new);
    }

    private boolean esAutomatico(Sala sala) {
        return sala.getModoAvance() == null || sala.getModoAvance() == ModoAvance.AUTOMATICO;
    }

    private void programarTemporizadorPregunta(Sala sala) {
        SalaRuntime rt = runtime(sala);
        rt.cancelarTemporizadores();
        rt.preguntaAbierta.set(true);
        long delay = sala.getTiempoPorPregunta();
        
        rt.tareaPregunta = rt.programador.schedule(() -> {
            logger.info("[Sala {}] [{}] Temporizador finalizado", sala.getPin(), Thread.currentThread().getName());
            rt.preguntaAbierta.set(false);
            try {
                forzarFinPregunta(sala);
            } catch (Exception ex) {
                logger.warn("[Sala {}] Error al finalizar pregunta: {}", sala.getPin(), ex.getMessage());
            }
        }, delay, TimeUnit.SECONDS);
        
        logger.info("[Sala {}] [{}] Temporizador iniciado ({}s)", sala.getPin(), Thread.currentThread().getName(), delay);
    }

    private void programarTemporizadorResultados(Sala sala) {
        SalaRuntime rt = runtime(sala);
        rt.tareaResultados = rt.programador.schedule(() -> {
            logger.info("[Sala {}] [{}] Fin resultados, siguiente pregunta", sala.getPin(), Thread.currentThread().getName());
            try {
                siguientePregunta(sala);
            } catch (Exception ex) {
                logger.warn("[Sala {}] Error al avanzar: {}", sala.getPin(), ex.getMessage());
            }
        }, SEGUNDOS_RESULTADOS, TimeUnit.SECONDS);
    }

    private void limpiarRuntime(Sala sala) {
        SalaRuntime rt = runtimes.remove(sala.getPin());
        if (rt != null) rt.apagar();
    }

    @PreDestroy
    public void apagar() {
        for (SalaRuntime rt : runtimes.values()) {
            rt.apagar();
        }
        runtimes.clear();
        poolRespuestas.shutdownNow();
    }

    // Clase interna para gestionar el estado de cada sala en memoria
    private static final class SalaRuntime {
        final String pin;
        final ScheduledExecutorService programador;
        final AtomicBoolean preguntaAbierta = new AtomicBoolean(false);
        final ConcurrentHashMap<String, String> respondidas = new ConcurrentHashMap<>();
        final ConcurrentHashMap<Long, Integer> puntuaciones = new ConcurrentHashMap<>();
        final Object bloqueo = new Object();
        ScheduledFuture<?> tareaPregunta;
        ScheduledFuture<?> tareaResultados;

        SalaRuntime(String pin) {
            this.pin = pin;
            this.programador = Executors.newSingleThreadScheduledExecutor(new FabricaHilos("sala-" + pin + "-timer"));
        }

        void cancelarTemporizadores() {
            if (tareaPregunta != null) tareaPregunta.cancel(false);
            if (tareaResultados != null) tareaResultados.cancel(false);
        }

        void apagar() {
            cancelarTemporizadores();
            programador.shutdownNow();
            respondidas.clear();
            puntuaciones.clear();
        }
    }

    // Fábrica de hilos con nombres personalizados
    
    private static final class FabricaHilos implements ThreadFactory {
        private final String prefijo;
        private int contador = 1;

        FabricaHilos(String prefijo) {
            this.prefijo = prefijo;
        }

        @Override
        public synchronized Thread newThread(Runnable r) {
            Thread t = new Thread(r);
            t.setName(prefijo + "-" + contador++);
            t.setDaemon(true);
            return t;
        }
    }
}