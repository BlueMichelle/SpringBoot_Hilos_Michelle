package com.michelle.quizlive.service;

import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.repository.AnfitrionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class AnfitrionActualService {

    private final AnfitrionRepository anfitrionRepository;

    public AnfitrionActualService(AnfitrionRepository anfitrionRepository) {
        this.anfitrionRepository = anfitrionRepository;
    }

    public Anfitrion obtenerAnfitrionActual() {
        Anfitrion a = obtenerAnfitrionONull();
        if (a == null) {
            throw new RuntimeException("Debes iniciar sesion");
        }
        return a;
    }

    public Anfitrion obtenerAnfitrionONull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        
        Object principal = auth.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return anfitrionRepository.findByNombreUsuario(userDetails.getUsername()).orElse(null);
        }
        if (principal instanceof String username) {
            if ("anonymousUser".equals(username)) return null;
            return anfitrionRepository.findByNombreUsuario(username).orElse(null);
        }
        return null;
    }
}