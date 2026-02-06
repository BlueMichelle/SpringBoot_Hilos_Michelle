package com.michelle.quizlive.service;


import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.repository.AnfitrionRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AutenticacionService {

    private final AnfitrionRepository anfitrionRepository;
    private final PasswordEncoder passwordEncoder;

    public AutenticacionService(AnfitrionRepository anfitrionRepository, PasswordEncoder passwordEncoder) {
        this.anfitrionRepository = anfitrionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Anfitrion registrar(String nombreUsuario, String contrasena) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new RuntimeException("El nombre de usuario es obligatorio");
        }
        if (contrasena == null || contrasena.isBlank()) {
            throw new RuntimeException("La contraseña es obligatoria");
        }
        if (anfitrionRepository.findByNombreUsuario(nombreUsuario).isPresent()) {
            throw new RuntimeException("Ese nombre de usuario ya existe");
        }

        Anfitrion a = new Anfitrion();
        a.setNombreUsuario(nombreUsuario.trim());
        a.setContrasena(passwordEncoder.encode(contrasena.trim()));
        a.setRol("HOST");

        return anfitrionRepository.save(a);
    }
}