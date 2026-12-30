package com.hotelmanager.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="reserva_habitaciones",uniqueConstraints=@UniqueConstraint(name="uq_reserva_habitacion",columnNames={"reserva_id","habitacion_id"}),indexes=@Index(name="idx_reserva_habitacion",columnList="habitacion_id"))
public class ReservaHabitacion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="reserva_id",nullable=false,foreignKey=@ForeignKey(name="fk_linea_reserva")) private Reserva reserva;
    @ManyToOne(fetch=FetchType.EAGER,optional=false)
    @JoinColumn(name="habitacion_id",nullable=false,foreignKey=@ForeignKey(name="fk_linea_habitacion")) private Habitacion habitacion;
    @Column(name="capacidad_reservada",nullable=false) private Integer capacidadReservada;
    @Column(name="precio_noche",nullable=false,precision=10,scale=2) private BigDecimal precioNoche;
    protected ReservaHabitacion(){}
    public ReservaHabitacion(Reserva reserva,Habitacion habitacion){
        this.reserva=reserva;this.habitacion=habitacion;
        this.capacidadReservada=habitacion.getCapacidad();this.precioNoche=habitacion.getPrecio();
    }
    public Habitacion getHabitacion(){return habitacion;}
    public Integer getCapacidadReservada(){return capacidadReservada;}
    public BigDecimal getPrecioNoche(){return precioNoche;}
}
