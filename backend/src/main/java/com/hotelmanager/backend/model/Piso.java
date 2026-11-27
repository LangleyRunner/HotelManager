package com.hotelmanager.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "pisos", uniqueConstraints = @UniqueConstraint(name="uq_piso_hotel_nombre", columnNames={"hotel_id","nombre"}))
public class Piso {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    // Nullable during schema upgrade; the migration assigns all existing rows before requests are served.
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="hotel_id", foreignKey=@ForeignKey(name="fk_piso_hotel"))
    private Hotel hotel;
    public Hotel getHotel(){return hotel;}
    public void setHotel(Hotel value){hotel=value;}
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
