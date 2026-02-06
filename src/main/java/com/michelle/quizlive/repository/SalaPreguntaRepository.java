package com.michelle.quizlive.repository;

import com.michelle.quizlive.model.Sala;
import com.michelle.quizlive.model.SalaPregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SalaPreguntaRepository extends JpaRepository<SalaPregunta, Long> {
    long countBySala(Sala sala);
    void deleteBySala(Sala sala);
    List<SalaPregunta> findBySalaOrderByOrdenAsc(Sala sala);
    Optional<SalaPregunta> findBySalaAndOrden(Sala sala, int orden);
}
