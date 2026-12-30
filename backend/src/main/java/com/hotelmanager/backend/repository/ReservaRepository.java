package com.hotelmanager.backend.repository;

import com.hotelmanager.backend.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface ReservaRepository extends JpaRepository<Reserva,Long> {
    @EntityGraph(attributePaths={"habitaciones","habitaciones.habitacion","habitaciones.habitacion.hotel","habitaciones.habitacion.piso"})
    Optional<Reserva> findByClaveConfirmacion(UUID clave);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reserva r where r.id=:id")
    Optional<Reserva> buscarParaActualizar(@Param("id") Long id);
    @Query("select distinct l.habitacion.id from ReservaHabitacion l where l.reserva.estado=com.hotelmanager.backend.model.EstadoReserva.ACTIVA and l.reserva.fechaEntrada < :salida and l.reserva.fechaSalida > :entrada")
    Set<Long> habitacionesOcupadas(@Param("entrada") LocalDate entrada,@Param("salida") LocalDate salida);
    @Query("select distinct l.habitacion.hotel.id from ReservaHabitacion l where l.reserva.id=:id order by l.habitacion.hotel.id")
    List<Long> hotelesDeReserva(@Param("id") Long id);
    @Query("select r.id from Reserva r where (:hotelId is null or exists (select l.id from ReservaHabitacion l where l.reserva=r and l.habitacion.hotel.id=:hotelId)) order by r.id desc")
    List<Long> listarIds(@Param("hotelId") Long hotelId, org.springframework.data.domain.Pageable page);
    @EntityGraph(attributePaths={"habitaciones","habitaciones.habitacion","habitaciones.habitacion.hotel","habitaciones.habitacion.piso"})
    List<Reserva> findByIdIn(List<Long> ids);
    @Query("select count(l)>0 from ReservaHabitacion l where l.habitacion.id=:id and l.reserva.estado=com.hotelmanager.backend.model.EstadoReserva.ACTIVA and l.reserva.fechaSalida>:hoy")
    boolean tieneReservasActivas(@Param("id") Long id,@Param("hoy") LocalDate hoy);
    @Query("select count(l)>0 from ReservaHabitacion l where l.habitacion.id=:id")
    boolean tieneHistorial(@Param("id") Long id);
}
