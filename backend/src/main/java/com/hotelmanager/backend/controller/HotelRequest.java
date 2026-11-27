package com.hotelmanager.backend.controller;
import jakarta.validation.constraints.*;
public record HotelRequest(
    @NotBlank @Size(max=100) String nombre,
    @NotBlank @Size(max=200) String direccion,
    @NotBlank @Size(max=100) String ciudad
) {}
