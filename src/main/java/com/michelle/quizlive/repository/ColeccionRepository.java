package com.michelle.quizlive.repository;



import com.michelle.quizlive.model.Coleccion;
import com.michelle.quizlive.model.Anfitrion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ColeccionRepository extends JpaRepository<Coleccion, Long> {
    List<Coleccion> findByPropietario(Anfitrion propietario);
}

/*
 * Explicación en Anfitrión.
*/
