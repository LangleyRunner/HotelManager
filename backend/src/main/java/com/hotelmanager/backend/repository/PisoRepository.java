package com.hotelmanager.backend.repository;
import com.hotelmanager.backend.model.Piso;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PisoRepository extends JpaRepository<Piso,Long> {
    List<Piso> findByHotelIdOrderByNombreAsc(Long hotelId);
    boolean existsByHotelId(Long hotelId);
    boolean existsByHotelIdAndNombreIgnoreCaseAndIdNot(Long hotelId,String nombre,Long id);
}
