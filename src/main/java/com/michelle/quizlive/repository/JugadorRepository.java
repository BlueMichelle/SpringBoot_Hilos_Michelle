package com.michelle.quizlive.repository;

import com.michelle.quizlive.model.Jugador;
import com.michelle.quizlive.model.Sala;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {
    List<Jugador> findBySalaOrderByUnidoEnAsc(Sala sala);
    List<Jugador> findBySalaOrderByPuntuacionDescNombreAsc(Sala sala);
    Optional<Jugador> findBySalaAndNombre(Sala sala, String nombre);
    long countBySala(Sala sala);
    long countBySalaAndUltimaVezVistoAfter(Sala sala, LocalDateTime limite);
    void deleteBySala(Sala sala);
}