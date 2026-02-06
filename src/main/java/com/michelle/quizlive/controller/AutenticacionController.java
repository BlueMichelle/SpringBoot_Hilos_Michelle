package com.michelle.quizlive.controller;

import com.michelle.quizlive.service.AutenticacionService;
import com.michelle.quizlive.service.AnfitrionActualService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AutenticacionController {

    private final AutenticacionService autenticacionService;
    private final AnfitrionActualService anfitrionActualService;

    public AutenticacionController(AutenticacionService autenticacionService, 
                                   AnfitrionActualService anfitrionActualService) {
        this.autenticacionService = autenticacionService;
        this.anfitrionActualService = anfitrionActualService;
    }

    @GetMapping("/login")
    public String formularioLogin() {
        if (anfitrionActualService.obtenerAnfitrionONull() != null) {
            return "redirect:/colecciones";
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String formularioRegistro() {
        if (anfitrionActualService.obtenerAnfitrionONull() != null) {
            return "redirect:/colecciones";
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String registrar(@RequestParam String username,
                            @RequestParam String password,
                            Model model) {
        try {
            autenticacionService.registrar(username, password);
            return "redirect:/login?registered";
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("username", username);
            return "auth/register";
        }
    }
}