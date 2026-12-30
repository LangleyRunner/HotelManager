package com.hotelmanager.backend.controller;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
public record ReservaRequest(
    @NotNull UUID claveConfirmacion,
    @NotBlank @Size(max=100) String nombreGrupo,
    @NotNull LocalDate fechaEntrada,
    @NotNull LocalDate fechaSalida,
    @NotNull @Min(1) @Max(200) Integer cantidadHuespedes,
    @NotNull Boolean permitirVariosHoteles,
    @NotNull @Size(min=1,max=200) List<@NotNull @Positive Long> habitacionIds,
    @NotNull @DecimalMin("0.01") BigDecimal precioCotizadoNoche
) {}
