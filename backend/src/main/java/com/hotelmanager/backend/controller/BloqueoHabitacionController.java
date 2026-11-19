package com.hotelmanager.backend.controller;

import com.hotelmanager.backend.model.BloqueoHabitacion;
import com.hotelmanager.backend.service.BloqueoHabitacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bloqueos")
public class BloqueoHabitacionController {
    private final BloqueoHabitacionService service;
    public BloqueoHabitacionController(BloqueoHabitacionService service) { this.service = service; }
    @GetMapping public List<BloqueoHabitacion> listar() { return service.listar(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public BloqueoHabitacion crear(@Valid @RequestBody BloqueoRequest datos) { return service.crear(datos); }
    @PutMapping("/{id}")
    public BloqueoHabitacion actualizar(@PathVariable Long id, @Valid @RequestBody BloqueoRequest datos) {
        return service.actualizar(id, datos);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) { service.eliminar(id); }
    @GetMapping("/consulta")
    public BloqueoHabitacionService.Consulta consultar(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return service.consultar(inicio, fin);
    }
}
