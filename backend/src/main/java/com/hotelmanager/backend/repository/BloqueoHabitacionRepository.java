package com.hotelmanager.backend.repository;

import com.hotelmanager.backend.model.BloqueoHabitacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.*;

public interface BloqueoHabitacionRepository extends JpaRepository<BloqueoHabitacion, Long> {
    List<BloqueoHabitacion> findAllByOrderByFechaInicioAscIdAsc();
    boolean existsByHabitacionId(Long habitacionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BloqueoHabitacion b where b.id = :id")
    Optional<BloqueoHabitacion> buscarParaActualizar(@Param("id") Long id);
    @Query("select count(b) from BloqueoHabitacion b where b.habitacion.id = :habitacion and b.id <> :excluir and b.fechaInicio <= :fin and b.fechaFin >= :inicio")
    long contarCruces(@Param("habitacion") Long habitacion, @Param("inicio") LocalDate inicio,
        @Param("fin") LocalDate fin, @Param("excluir") Long excluir);
    @Query("select b from BloqueoHabitacion b where b.fechaInicio <= :fin and b.fechaFin >= :inicio order by b.fechaInicio, b.id")
    List<BloqueoHabitacion> buscarCruces(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);
}
