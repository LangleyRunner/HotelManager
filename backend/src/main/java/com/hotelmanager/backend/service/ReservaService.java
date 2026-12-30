
package com.hotelmanager.backend.service;

import com.hotelmanager.backend.controller.*;
import com.hotelmanager.backend.model.*;
import com.hotelmanager.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReservaService {
    private final ReservaRepository reservas;
    private final HabitacionRepository habitaciones;
    private final HotelService hoteles;
    private final AsignacionAlgorithm algoritmo;
    public ReservaService(ReservaRepository reservas,HabitacionRepository habitaciones,HotelService hoteles,AsignacionAlgorithm algoritmo){
        this.reservas=reservas;this.habitaciones=habitaciones;this.hoteles=hoteles;this.algoritmo=algoritmo;
    }
    public static LocalDate hoy(){return LocalDate.now(ZoneId.of("America/Guayaquil"));}
    private void fechas(LocalDate entrada,LocalDate salida){
        if(entrada==null||salida==null||entrada.isBefore(hoy())||!salida.isAfter(entrada))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La entrada debe ser hoy o posterior y la salida debe ser posterior a la entrada");
        if(ChronoUnit.DAYS.between(entrada,salida)>365)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La estancia admite como máximo 365 noches");
    }
    private boolean configurada(Habitacion h){return h.getHotel()!=null&&h.getPiso()!=null&&
        h.getHotel().getId().equals(h.getPiso().getHotel().getId())&&h.getCapacidad()!=null&&h.getCapacidad()>0&&h.getPrecio()!=null&&h.getPrecio().signum()>0;}
    private boolean habilitada(Habitacion h){return configurada(h)&&h.getEstadoOperativo()==EstadoOperativo.HABILITADA;}
    private List<Habitacion> catalogo(Long hotelId){
        if(hotelId!=null){hoteles.buscar(hotelId);return habitaciones.findByHotelIdOrderByNumeroAsc(hotelId);}
        return habitaciones.findAll();
    }
    private AsignacionAlgorithm.Candidata candidata(Habitacion h,int capacidad,BigDecimal precio){
        return new AsignacionAlgorithm.Candidata(h.getId(),h.getHotel().getId(),h.getHotel().getNombre(),h.getHotel().getCiudad(),
            h.getPiso()==null?null:h.getPiso().getId(),h.getPiso()==null?"Sin piso":h.getPiso().getNombre(),h.getNumero(),capacidad,precio);
    }
    private AsignacionAlgorithm.Candidata candidata(Habitacion h){return candidata(h,h.getCapacidad(),h.getPrecio());}
    public record Capacidad(Long hotelId,LocalDate fechaEntrada,LocalDate fechaSalida,long capacidadHabilitada,
        long capacidadComprometida,long capacidadNoDisponibleManual,long capacidadDisponible,int habitacionesDisponibles){}
    @Transactional(readOnly=true)
    public Capacidad capacidad(Long hotelId,LocalDate entrada,LocalDate salida){
        fechas(entrada,salida);List<Habitacion> lista=catalogo(hotelId);Set<Long> ocupadas=reservas.habitacionesOcupadas(entrada,salida);
        long total=0,comprometida=0,manual=0,libre=0;int libres=0;
        for(Habitacion h:lista)if(habilitada(h)){
            total+=h.getCapacidad();
            if(ocupadas.contains(h.getId()))comprometida+=h.getCapacidad();
            else if(!Boolean.TRUE.equals(h.getDisponible()))manual+=h.getCapacidad();
            else{libre+=h.getCapacidad();libres++;}
        }
        return new Capacidad(hotelId,entrada,salida,total,comprometida,manual,libre,libres);
    }
    public record Propuesta(boolean encontrada,String mensaje,LocalDate fechaEntrada,LocalDate fechaSalida,int cantidadHuespedes,
        boolean permitirVariosHoteles,long noches,long capacidadDisponible,long capacidadAsignada,long plazasSobrantes,
        int cantidadHoteles,BigDecimal precioNoche,BigDecimal totalEstancia,List<AsignacionAlgorithm.Candidata> habitaciones){}
    @Transactional(readOnly=true)
    public Propuesta proponer(AsignacionRequest datos){
        fechas(datos.fechaEntrada(),datos.fechaSalida());
        Set<Long> ocupadas=reservas.habitacionesOcupadas(datos.fechaEntrada(),datos.fechaSalida());
        List<AsignacionAlgorithm.Candidata> disponibles=catalogo(datos.hotelId()).stream().filter(this::habilitada)
            .filter(h->Boolean.TRUE.equals(h.getDisponible())&&!ocupadas.contains(h.getId())).map(this::candidata).toList();
        long libre=disponibles.stream().mapToLong(AsignacionAlgorithm.Candidata::capacidad).sum();
        if(disponibles.size()>1000||disponibles.stream().map(AsignacionAlgorithm.Candidata::hotelId).distinct().count()>50)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"El catálogo es demasiado grande para esta búsqueda. Selecciona un hotel.");
        Optional<AsignacionAlgorithm.Plan> plan=algoritmo.buscar(disponibles,datos.cantidadHuespedes(),datos.permitirVariosHoteles());
        long noches=ChronoUnit.DAYS.between(datos.fechaEntrada(),datos.fechaSalida());
        if(plan.isEmpty())return new Propuesta(false,datos.permitirVariosHoteles()?"No hay capacidad suficiente durante todo el periodo.":
            "No hay una combinación suficiente dentro de un solo hotel. Puedes permitir varios hoteles y comparar todos.",
            datos.fechaEntrada(),datos.fechaSalida(),datos.cantidadHuespedes(),datos.permitirVariosHoteles(),noches,libre,0,0,0,BigDecimal.ZERO,BigDecimal.ZERO,List.of());
        var p=plan.get();
        return new Propuesta(true,"Propuesta disponible. Confirma para reservar las habitaciones.",datos.fechaEntrada(),datos.fechaSalida(),
            datos.cantidadHuespedes(),datos.permitirVariosHoteles(),noches,libre,p.capacidad(),p.capacidad()-datos.cantidadHuespedes(),p.hoteles(),
            p.precioNoche(),p.precioNoche().multiply(BigDecimal.valueOf(noches)),p.habitaciones());
    }
    public record Vista(Long id,String nombreGrupo,LocalDate fechaEntrada,LocalDate fechaSalida,int cantidadHuespedes,
        EstadoReserva estado,long capacidadAsignada,BigDecimal precioNoche,BigDecimal totalEstancia,List<AsignacionAlgorithm.Candidata> habitaciones){}
    private Vista vista(Reserva r){
        List<AsignacionAlgorithm.Candidata> lista=r.getHabitaciones().stream()
            .map(l->candidata(l.getHabitacion(),l.getCapacidadReservada(),l.getPrecioNoche()))
            .sorted(Comparator.comparing(AsignacionAlgorithm.Candidata::hotelId).thenComparing(AsignacionAlgorithm.Candidata::numero)).toList();
        long capacidad=lista.stream().mapToLong(AsignacionAlgorithm.Candidata::capacidad).sum();
        BigDecimal precio=lista.stream().map(AsignacionAlgorithm.Candidata::precioNoche).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new Vista(r.getId(),r.getNombreGrupo(),r.getFechaEntrada(),r.getFechaSalida(),r.getCantidadHuespedes(),r.getEstado(),capacidad,
            precio,precio.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(r.getFechaEntrada(),r.getFechaSalida()))),lista);
    }
    private void bloquearHoteles(Collection<Long> ids){for(Long id:new TreeSet<>(ids))hoteles.bloquear(id);}
    private boolean mismaSolicitud(Reserva r,ReservaRequest d){
        Set<Long> ids=r.getHabitaciones().stream().map(l->l.getHabitacion().getId()).collect(Collectors.toSet());
        return r.isPermitirVariosHoteles()==d.permitirVariosHoteles()&&r.getNombreGrupo().equals(d.nombreGrupo().strip())&&r.getFechaEntrada().equals(d.fechaEntrada())&&
            r.getFechaSalida().equals(d.fechaSalida())&&r.getCantidadHuespedes().equals(d.cantidadHuespedes())&&
            ids.equals(new HashSet<>(d.habitacionIds()))&&vista(r).precioNoche().compareTo(d.precioCotizadoNoche())==0;
    }
    public Vista confirmar(ReservaRequest datos){
        fechas(datos.fechaEntrada(),datos.fechaSalida());
        Set<Long> ids=new HashSet<>(datos.habitacionIds());
        if(ids.size()!=datos.habitacionIds().size())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No repitas habitaciones");
        // Read only identifiers before acquiring hotel locks; refresh all room data afterwards.
        List<Habitacion> primeras=habitaciones.findAllById(ids);
        if(primeras.size()!=ids.size())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Una habitación ya no existe");
        List<Long> hotelesIds=primeras.stream().map(h->h.getHotel().getId()).distinct().sorted().toList();
        bloquearHoteles(hotelesIds);
        Optional<Reserva> previa=reservas.findByClaveConfirmacion(datos.claveConfirmacion());
        if(previa.isPresent()){
            if(!mismaSolicitud(previa.get(),datos))throw new ResponseStatusException(HttpStatus.CONFLICT,"La clave de confirmación ya se utilizó para otra solicitud");
            return vista(previa.get());
        }
        // Clear the persistence context to avoid using entities read before waiting for a concurrent write.
        entityManager.clear();
        List<Habitacion> lista=habitaciones.findAllById(ids);
        if(lista.size()!=ids.size())throw new ResponseStatusException(HttpStatus.CONFLICT,"El catálogo cambió; vuelve a buscar");
        if(!datos.permitirVariosHoteles()&&hotelesIds.size()>1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No autorizaste repartir el grupo entre hoteles");
        Set<Long> ocupadas=reservas.habitacionesOcupadas(datos.fechaEntrada(),datos.fechaSalida());
        for(Habitacion h:lista)if(!habilitada(h)||!Boolean.TRUE.equals(h.getDisponible())||ocupadas.contains(h.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Una habitación dejó de estar disponible. Vuelve a buscar una propuesta.");
        long capacidad=lista.stream().mapToLong(Habitacion::getCapacidad).sum();
        if(capacidad<datos.cantidadHuespedes())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Las habitaciones no tienen capacidad suficiente");
        BigDecimal precio=lista.stream().map(Habitacion::getPrecio).reduce(BigDecimal.ZERO,BigDecimal::add);
        if(precio.compareTo(datos.precioCotizadoNoche())!=0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Cambió la tarifa; vuelve a buscar antes de confirmar");
        Reserva r=new Reserva();r.setClaveConfirmacion(datos.claveConfirmacion());r.setNombreGrupo(datos.nombreGrupo().strip());
        r.setPermitirVariosHoteles(datos.permitirVariosHoteles());r.setFechaEntrada(datos.fechaEntrada());r.setFechaSalida(datos.fechaSalida());r.setCantidadHuespedes(datos.cantidadHuespedes());
        lista.sort(Comparator.comparing(Habitacion::getId));
        lista.forEach(h->r.getHabitaciones().add(new ReservaHabitacion(r,h)));
        return vista(reservas.saveAndFlush(r));
    }
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    @Transactional(readOnly=true)
    public List<Vista> listar(Long hotelId,int pagina){
        if(hotelId!=null)hoteles.buscar(hotelId);
        if(pagina<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Página inválida");
        List<Long> ids=reservas.listarIds(hotelId,PageRequest.of(pagina,50));if(ids.isEmpty())return List.of();
        return reservas.findByIdIn(ids).stream().sorted(Comparator.comparing(Reserva::getId).reversed()).map(this::vista).toList();
    }
    public Vista cancelar(Long id){
        bloquearHoteles(reservas.hotelesDeReserva(id));
        Reserva r=reservas.buscarParaActualizar(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"La reserva no existe"));
        if(r.getEstado()==EstadoReserva.CANCELADA)return vista(r);
        if(!r.getFechaSalida().isAfter(hoy()))throw new ResponseStatusException(HttpStatus.CONFLICT,"La estancia ya finalizó; se conserva el registro");
        r.setEstado(EstadoReserva.CANCELADA);reservas.flush();return vista(r);
    }
}
