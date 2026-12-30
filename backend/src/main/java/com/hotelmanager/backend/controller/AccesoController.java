package com.hotelmanager.backend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccesoController {
    // GET muestra el formulario; POST /login lo procesa Spring Security.
    @GetMapping("/login")
    public String mostrarAcceso() {
        return "redirect:/login.html";
    }
}
