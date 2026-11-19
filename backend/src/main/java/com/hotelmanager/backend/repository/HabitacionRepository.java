package com.hotelmanager.backend.repository;

import com.hotelmanager.backend.model.Habitacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HabitacionRepository
        extends JpaRepository<Habitacion, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select h from Habitacion h where h.id = :id")
    java.util.Optional<Habitacion> buscarParaActualizar(@org.springframework.data.repository.query.Param("id") Long id);
    boolean existsByPisoId(Long pisoId);
}
