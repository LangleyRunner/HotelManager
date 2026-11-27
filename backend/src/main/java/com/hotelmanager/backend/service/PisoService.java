package com.hotelmanager.backend.service;
import com.hotelmanager.backend.controller.PisoRequest;
import com.hotelmanager.backend.model.*;
import com.hotelmanager.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Service @Transactional
public class PisoService {
    private final PisoRepository pisos;
    private final HabitacionRepository habitaciones;
    private final HotelService hoteles;
    public PisoService(PisoRepository pisos,HabitacionRepository habitaciones,HotelService hoteles){
        this.pisos=pisos;this.habitaciones=habitaciones;this.hoteles=hoteles;
    }
    @Transactional(readOnly=true) public List<Piso> listar(Long hotelId){hoteles.buscar(hotelId);return pisos.findByHotelIdOrderByNombreAsc(hotelId);}
    @Transactional(readOnly=true) public Piso buscar(Long id){return pisos.findById(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"El piso no existe"));}
    public Piso crear(PisoRequest d){return guardar(new Piso(),d);}
    public Piso actualizar(Long id,PisoRequest d){
        Piso p=buscar(id);
        if(!p.getHotel().getId().equals(d.hotelId())) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "El piso pertenece a otro hotel. Crea un piso en el hotel de destino y reasigna las habitaciones.");
        return guardar(p,d);
    }
    private Piso guardar(Piso p,PisoRequest d){
        Hotel h=hoteles.bloquear(d.hotelId());String nombre=d.nombre().strip();
        if(pisos.existsByHotelIdAndNombreIgnoreCaseAndIdNot(h.getId(),nombre,p.getId()==null?-1L:p.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe un piso con ese nombre en este hotel");
        p.setNombre(nombre);p.setHotel(h);return pisos.saveAndFlush(p);
    }
    public void eliminar(Long id){
        Piso p=buscar(id);hoteles.bloquear(p.getHotel().getId());
        if(habitaciones.existsByPisoId(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "No puedes eliminar un piso con habitaciones asignadas");
        pisos.delete(p);pisos.flush();
    }
}
