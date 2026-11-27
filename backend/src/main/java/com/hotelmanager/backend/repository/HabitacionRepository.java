package com.hotelmanager.backend.repository;
import com.hotelmanager.backend.model.Habitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface HabitacionRepository extends JpaRepository<Habitacion,Long> {
    List<Habitacion> findByHotelIdOrderByNumeroAsc(Long hotelId);
    boolean existsByPisoId(Long pisoId);
    boolean existsByHotelId(Long hotelId);
    boolean existsByHotelIdAndNumeroAndIdNot(Long hotelId,Integer numero,Long id);
}
