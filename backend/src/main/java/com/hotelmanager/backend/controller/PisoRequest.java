package com.hotelmanager.backend.controller;
import jakarta.validation.constraints.*;
public record PisoRequest(
    @NotBlank @Size(max=60) String nombre,
    @NotNull @Positive Long hotelId
) {}
