
package com.hotelmanager.backend.controller;
import com.hotelmanager.backend.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;
@RestController
@RequestMapping("/api")
public class ReservaController {
    private final ReservaService service;
    public ReservaController(ReservaService service){this.service=service;}
    @PostMapping("/asignaciones/proponer")
    public ReservaService.Propuesta proponer(@Valid @RequestBody AsignacionRequest datos){return service.proponer(datos);}
    @GetMapping("/capacidad")
    public ReservaService.Capacidad capacidad(@RequestParam Long hotelId,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate entrada,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate salida){return service.capacidad(hotelId,entrada,salida);}
    @PostMapping("/reservas") @ResponseStatus(HttpStatus.CREATED)
    public ReservaService.Vista confirmar(@Valid @RequestBody ReservaRequest datos){return service.confirmar(datos);}
    @GetMapping("/reservas")
    public List<ReservaService.Vista> listar(@RequestParam(required=false) Long hotelId,@RequestParam(defaultValue="0") int pagina){return service.listar(hotelId,pagina);}
    @PostMapping("/reservas/{id}/cancelar")
    public ReservaService.Vista cancelar(@PathVariable Long id){return service.cancelar(id);}
}
