package com.hotelmanager.backend.service;
import com.hotelmanager.backend.controller.HabitacionRequest;
import com.hotelmanager.backend.model.*;
import com.hotelmanager.backend.repository.HabitacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;
@Service @Transactional
public class HabitacionService {
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    private final HabitacionRepository repository;
    private final PisoService pisos;
    private final HotelService hoteles;
    private final com.hotelmanager.backend.repository.ReservaRepository reservas;
    public HabitacionService(HabitacionRepository repository,PisoService pisos,HotelService hoteles,com.hotelmanager.backend.repository.ReservaRepository reservas){
        this.repository=repository;this.pisos=pisos;this.hoteles=hoteles;this.reservas=reservas;
    }
    @Transactional(readOnly=true) public List<Habitacion> listar(Long hotelId){hoteles.buscar(hotelId);return repository.findByHotelIdOrderByNumeroAsc(hotelId);}
    @Transactional(readOnly=true) public Habitacion buscarPorId(Long id){return repository.findById(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND,"Habitación no encontrada"));}
    public Habitacion crear(HabitacionRequest d){return guardar(new Habitacion(),d);}
    public Habitacion actualizar(Long id,HabitacionRequest d){
        Habitacion h=buscarPorId(id);
        if(!h.getHotel().getId().equals(d.hotelId())) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "No se puede trasladar la habitación a otro hotel desde este formulario");
        return guardar(h,d);
    }
    private Habitacion guardar(Habitacion h,HabitacionRequest d){
        Hotel hotel=hoteles.bloquear(d.hotelId());
        if(h.getId()!=null)entityManager.refresh(h);
        Piso piso=pisos.buscar(d.pisoId());
        if(!piso.getHotel().getId().equals(hotel.getId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
            "El piso seleccionado no pertenece al hotel elegido");
        if(repository.existsByHotelIdAndNumeroAndIdNot(hotel.getId(),d.numero(),h.getId()==null?-1L:h.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe esa habitación en este hotel");
        if(h.getId()!=null&&reservas.tieneReservasActivas(h.getId(),ReservaService.hoy())&&(
            !java.util.Objects.equals(h.getCapacidad(),d.capacidad())||h.getPiso()==null||!h.getPiso().getId().equals(d.pisoId())||
            h.getEstadoOperativo()!=d.estadoOperativo()||!java.util.Objects.equals(h.getDisponible(),d.disponible())))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La habitación tiene reservas activas. Cancélalas antes de cambiar su capacidad, piso, operación o disponibilidad.");
        h.setHotel(hotel);h.setPiso(piso);h.setNumero(d.numero());h.setTipo(d.tipo().strip());
        h.setPrecio(d.precio());h.setDisponible(d.disponible());h.setCapacidad(d.capacidad());h.setEstadoOperativo(d.estadoOperativo());
        return repository.saveAndFlush(h);
    }
    public void eliminar(Long id){
        Habitacion h=buscarPorId(id);hoteles.bloquear(h.getHotel().getId());
        if(reservas.tieneHistorial(id))throw new ResponseStatusException(HttpStatus.CONFLICT,"La habitación tiene historial de reservas y no puede eliminarse");
        repository.delete(h);repository.flush();
    }
}
