package com.hotelmanager.backend.service;

import com.hotelmanager.backend.controller.BloqueoRequest;
import com.hotelmanager.backend.model.*;
import com.hotelmanager.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional
public class BloqueoHabitacionService {
    private final BloqueoHabitacionRepository bloqueos;
    private final HabitacionRepository habitaciones;
    public BloqueoHabitacionService(BloqueoHabitacionRepository bloqueos, HabitacionRepository habitaciones) {
        this.bloqueos = bloqueos; this.habitaciones = habitaciones;
    }
    @Transactional(readOnly = true)
    public List<BloqueoHabitacion> listar() { return bloqueos.findAllByOrderByFechaInicioAscIdAsc(); }
    private BloqueoHabitacion buscarParaActualizar(Long id) {
        return bloqueos.buscarParaActualizar(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "El bloqueo no existe"));
    }
    private Habitacion bloquearHabitacion(Long id) {
        return habitaciones.buscarParaActualizar(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "La habitación no existe"));
    }
    public BloqueoHabitacion crear(BloqueoRequest datos) {
        validarFechas(datos.fechaInicio(), datos.fechaFin());
        Habitacion habitacion = bloquearHabitacion(datos.habitacionId());
        return guardar(new BloqueoHabitacion(), habitacion, datos);
    }
    public BloqueoHabitacion actualizar(Long id, BloqueoRequest datos) {
        validarFechas(datos.fechaInicio(), datos.fechaFin());
        BloqueoHabitacion bloqueo = buscarParaActualizar(id);
        // Lock both rooms in a stable order when a block is reassigned.
        for (Long roomId : new TreeSet<>(List.of(bloqueo.getHabitacion().getId(), datos.habitacionId()))) {
            bloquearHabitacion(roomId);
        }
        return guardar(bloqueo, bloquearHabitacion(datos.habitacionId()), datos);
    }
    private BloqueoHabitacion guardar(BloqueoHabitacion bloqueo, Habitacion habitacion, BloqueoRequest datos) {
        // The room lock serializes overlap checks and writes, including concurrent requests.
        if (bloqueos.contarCruces(habitacion.getId(), datos.fechaInicio(), datos.fechaFin(),
                bloqueo.getId() == null ? -1L : bloqueo.getId()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La habitación ya tiene un bloqueo que coincide con esas fechas");
        }
        bloqueo.setHabitacion(habitacion);
        bloqueo.setFechaInicio(datos.fechaInicio()); bloqueo.setFechaFin(datos.fechaFin());
        bloqueo.setMotivo(datos.motivo().strip());
        return bloqueos.saveAndFlush(bloqueo);
    }
    public void eliminar(Long id) { bloqueos.delete(buscarParaActualizar(id)); bloqueos.flush(); }
    private void validarFechas(LocalDate inicio, LocalDate fin) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "La fecha final debe ser igual o posterior a la fecha inicial");
        }
    }
    public record Consulta(LocalDate fechaInicio, LocalDate fechaFin,
        List<Habitacion> habitacionesSinBloqueos, List<BloqueoHabitacion> bloqueosCoincidentes) {}
    @Transactional(readOnly = true)
    public Consulta consultar(LocalDate inicio, LocalDate fin) {
        validarFechas(inicio, fin);
        List<BloqueoHabitacion> cruces = bloqueos.buscarCruces(inicio, fin);
        Set<Long> excluidas = new HashSet<>();
        cruces.forEach(b -> excluidas.add(b.getHabitacion().getId()));
        return new Consulta(inicio, fin, habitaciones.findAll().stream()
            .filter(h -> !excluidas.contains(h.getId())).toList(), cruces);
    }
}
