package com.hotelmanager.backend.service;
import com.hotelmanager.backend.controller.HotelRequest;
import com.hotelmanager.backend.model.Hotel;
import com.hotelmanager.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Service @Transactional
public class HotelService {
    private final HotelRepository hoteles;
    private final PisoRepository pisos;
    private final HabitacionRepository habitaciones;
    public HotelService(HotelRepository hoteles, PisoRepository pisos, HabitacionRepository habitaciones){
        this.hoteles=hoteles;this.pisos=pisos;this.habitaciones=habitaciones;
    }
    @Transactional(readOnly=true) public List<Hotel> listar(){return hoteles.findAllByOrderByNombreAscIdAsc();}
    @Transactional(readOnly=true) public Hotel buscar(Long id){return hoteles.findById(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"El hotel no existe"));}
    public Hotel bloquear(Long id){return hoteles.buscarParaActualizar(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"El hotel no existe"));}
    public Hotel crear(HotelRequest d){return guardar(new Hotel(),d);}
    public Hotel actualizar(Long id,HotelRequest d){return guardar(bloquear(id),d);}
    private Hotel guardar(Hotel h,HotelRequest d){
        h.setNombre(d.nombre().strip());h.setDireccion(d.direccion().strip());h.setCiudad(d.ciudad().strip());
        return hoteles.saveAndFlush(h);
    }
    public void eliminar(Long id){
        Hotel h=bloquear(id);
        if(pisos.existsByHotelId(id)||habitaciones.existsByHotelId(id)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,"No puedes eliminar un hotel que tiene pisos o habitaciones");
        hoteles.delete(h);hoteles.flush();
    }
}
