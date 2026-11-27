package com.hotelmanager.backend.controller;
import com.hotelmanager.backend.model.Hotel;
import com.hotelmanager.backend.service.HotelService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
@RestController @RequestMapping("/api/hoteles")
public class HotelController {
    private final HotelService service;
    public HotelController(HotelService service){this.service=service;}
    @GetMapping public List<Hotel> listar(){return service.listar();}
    @GetMapping("/{id}") public Hotel buscar(@PathVariable Long id){return service.buscar(id);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Hotel crear(@Valid @RequestBody HotelRequest datos){return service.crear(datos);}
    @PutMapping("/{id}") public Hotel actualizar(@PathVariable Long id,@Valid @RequestBody HotelRequest datos){return service.actualizar(id,datos);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id){service.eliminar(id);}
}
