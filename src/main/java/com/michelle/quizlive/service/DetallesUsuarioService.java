package com.michelle.quizlive.service;


import com.michelle.quizlive.model.Anfitrion;
import com.michelle.quizlive.repository.AnfitrionRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DetallesUsuarioService implements UserDetailsService {

    private final AnfitrionRepository anfitrionRepository;

    public DetallesUsuarioService(AnfitrionRepository anfitrionRepository) {
        this.anfitrionRepository = anfitrionRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String nombreUsuario) throws UsernameNotFoundException {
        Anfitrion anfitrion = anfitrionRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        String rol = anfitrion.getRol() == null || anfitrion.getRol().isBlank() 
                ? "HOST" : anfitrion.getRol().trim();

        return User.withUsername(anfitrion.getNombreUsuario())
                .password(anfitrion.getContrasena())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + rol)))
                .build();
    }
}