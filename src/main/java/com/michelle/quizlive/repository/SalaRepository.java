package com.michelle.quizlive.repository;

import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.model.Coleccion;
import com.michelle.quizlive.model.Sala;
import com.michelle.quizlive.model.EstadoSala;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SalaRepository extends JpaRepository<Sala, Long> {
    List<Sala> findByAnfitrion(Anfitrion anfitrion);
    Optional<Sala> findByPin(String pin);
    boolean existsByPin(String pin);
    long countByColeccion(Coleccion coleccion);
    List<Sala> findByEstadoAndUltimaActividadBefore(EstadoSala estado, LocalDateTime limite);
}
/*
 * Vamos ha buscar salas por anfitrión
 * Luego busca o verifica salas por pin
 * se cuenta las salas asociadas a una sola colección
 * Filtramos salas por estado(ENUM) y por tiempo de inactividad
 * Luego Spring JPA genera automatiacmente las consultas SQL según el nombre de los métodos como; findby..,existsBy.., por lo que no
 * necesitamos escribir SQL manualmente. :)
 */
