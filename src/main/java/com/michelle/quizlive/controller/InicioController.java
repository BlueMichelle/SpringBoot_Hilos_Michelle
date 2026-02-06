package com.michelle.quizlive.controller;


import com.michelle.quizlive.service.AnfitrionActualService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    private final AnfitrionActualService anfitrionActualService;

    public InicioController(AnfitrionActualService anfitrionActualService) {
        this.anfitrionActualService = anfitrionActualService;
    }

    @GetMapping("/")
    public String inicio() {
        if (anfitrionActualService.obtenerAnfitrionONull() == null) {
            return "redirect:/login";
        }
        return "redirect:/colecciones";
    }
}