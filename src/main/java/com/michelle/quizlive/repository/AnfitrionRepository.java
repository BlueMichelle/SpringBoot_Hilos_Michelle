package com.michelle.quizlive.repository;

import com.michelle.quizlive.model.Anfitrion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AnfitrionRepository extends JpaRepository<Anfitrion, Long> {
	
	Optional<Anfitrion> findByNombreUsuario(String nombreUsuario);
	}
/*
 * Definimos el paquete en el cual se encuentra la clase. ORGANIZACIÓN DEL PROYECTO!!
 * Base de datos
 * Interfaz de <Spring Data --> CRUD
 * 
 * Lo cual nos permite hacer operacines CRUD sobre anfitrion sin escribir código extra.(menos trabajo)
 * El metodo findby... es para buscar un anfitrión por nombre.
 */