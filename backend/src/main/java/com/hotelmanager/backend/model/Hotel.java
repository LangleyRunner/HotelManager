package com.hotelmanager.backend.model;
import jakarta.persistence.*;
@Entity
@Table(name="hoteles")
public class Hotel {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=100) private String nombre;
    @Column(nullable=false, length=200) private String direccion;
    @Column(nullable=false, length=100) private String ciudad;
    public Long getId(){return id;}
    public String getNombre(){return nombre;}
    public void setNombre(String value){nombre=value;}
    public String getDireccion(){return direccion;}
    public void setDireccion(String value){direccion=value;}
    public String getCiudad(){return ciudad;}
    public void setCiudad(String value){ciudad=value;}
}
