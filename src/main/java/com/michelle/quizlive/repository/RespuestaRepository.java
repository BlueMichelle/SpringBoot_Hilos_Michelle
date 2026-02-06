package com.michelle.quizlive.repository;

import com.michelle.quizlive.model.Jugador;
import com.michelle.quizlive.model.Respuesta;
import com.michelle.quizlive.model.Sala;
import com.michelle.quizlive.model.SalaPregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RespuestaRepository extends JpaRepository<Respuesta, Long> {
    boolean existsByJugadorAndSalaPregunta(Jugador jugador, SalaPregunta sp);
    Optional<Respuesta> findByJugadorAndSalaPregunta(Jugador jugador, SalaPregunta sp);
    long countBySalaPregunta(SalaPregunta sp);
    List<Respuesta> findBySalaPregunta(SalaPregunta sp);
    void deleteBySalaPreguntaSala(Sala sala);
}
/*
 * 1. Comprobamos si un jugador ya ha respondido a una pregunta : existsByJugadorAndSalaPregunta
 * 2. Obtenemos la respuetsa de un jugador a un pregunta: findByJugadorAndSalaPregunta
 * 3. Contamos todas las respuetas de una pregunta: countBySalaPregunta
 * 4. Listar todas las respuestas de una pregunta (findBySalaPregunta).
 * 5. Eliminar todas las respuestas de una sala (deleteBySalaPreguntaSala)
 * 
 * IMPORTANTE: POR QUE NO NECEITAMOS @QUERY --> POR QUE SPRING GENERA AUTOMATICAMENTE LAS CONSULTAS DE SQL GRACIAS A QUE LOS METODOS 
 * USAN LA CONVENCIÓN DE NOMBRES DE SPRING DATA JPA.
*/
