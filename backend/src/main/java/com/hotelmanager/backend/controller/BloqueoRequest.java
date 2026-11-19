package com.hotelmanager.backend.controller;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record BloqueoRequest(
    @NotNull @Positive Long habitacionId,
    @NotNull LocalDate fechaInicio,
    @NotNull LocalDate fechaFin,
    @NotBlank @Size(max = 250) String motivo
) {}
