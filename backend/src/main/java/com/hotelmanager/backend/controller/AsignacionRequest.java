package com.hotelmanager.backend.controller;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record AsignacionRequest(
    @NotNull LocalDate fechaEntrada,
    @NotNull LocalDate fechaSalida,
    @NotNull @Min(1) @Max(200) Integer cantidadHuespedes,
    @Positive Long hotelId,
    @NotNull Boolean permitirVariosHoteles
) {}
