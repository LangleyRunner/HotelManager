package com.hotelmanager.backend.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bloqueos_habitacion", indexes = @Index(name = "idx_bloqueo_habitacion_fechas", columnList = "habitacion_id,fecha_inicio,fecha_fin"))
public class BloqueoHabitacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bloqueo_habitacion"))
    private Habitacion habitacion;
    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;
    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;
    @Column(nullable = false, length = 250)
    private String motivo;
    public Long getId() { return id; }
    public Habitacion getHabitacion() { return habitacion; }
    public void setHabitacion(Habitacion value) { habitacion = value; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate value) { fechaInicio = value; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate value) { fechaFin = value; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String value) { motivo = value; }
}
