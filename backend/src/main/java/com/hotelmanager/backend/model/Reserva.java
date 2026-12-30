package com.hotelmanager.backend.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name="reservas", indexes=@Index(name="idx_reserva_fechas_estado",columnList="estado,fecha_entrada,fecha_salida"))
public class Reserva {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="clave_confirmacion",nullable=false,unique=true) private UUID claveConfirmacion;
    @Column(name="nombre_grupo",nullable=false,length=100) private String nombreGrupo;
    @Column(name="fecha_entrada",nullable=false) private LocalDate fechaEntrada;
    @Column(name="fecha_salida",nullable=false) private LocalDate fechaSalida;
    @Column(name="cantidad_huespedes",nullable=false) private Integer cantidadHuespedes;
    @Column(name="permitir_varios_hoteles",nullable=false) private boolean permitirVariosHoteles;
    public boolean isPermitirVariosHoteles(){return permitirVariosHoteles;}
    public void setPermitirVariosHoteles(boolean v){permitirVariosHoteles=v;}
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private EstadoReserva estado=EstadoReserva.ACTIVA;
    @OneToMany(mappedBy="reserva",cascade=CascadeType.PERSIST)
    private List<ReservaHabitacion> habitaciones=new ArrayList<>();
    public Long getId(){return id;}
    public UUID getClaveConfirmacion(){return claveConfirmacion;}
    public void setClaveConfirmacion(UUID v){claveConfirmacion=v;}
    public String getNombreGrupo(){return nombreGrupo;}
    public void setNombreGrupo(String v){nombreGrupo=v;}
    public LocalDate getFechaEntrada(){return fechaEntrada;}
    public void setFechaEntrada(LocalDate v){fechaEntrada=v;}
    public LocalDate getFechaSalida(){return fechaSalida;}
    public void setFechaSalida(LocalDate v){fechaSalida=v;}
    public Integer getCantidadHuespedes(){return cantidadHuespedes;}
    public void setCantidadHuespedes(Integer v){cantidadHuespedes=v;}
    public EstadoReserva getEstado(){return estado;}
    public void setEstado(EstadoReserva v){estado=v;}
    public List<ReservaHabitacion> getHabitaciones(){return habitaciones;}
}
