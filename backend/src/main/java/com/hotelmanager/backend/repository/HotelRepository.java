package com.hotelmanager.backend.repository;
import com.hotelmanager.backend.model.Hotel;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface HotelRepository extends JpaRepository<Hotel,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hotel h where h.id=:id")
    Optional<Hotel> buscarParaActualizar(@Param("id") Long id);
    List<Hotel> findAllByOrderByNombreAscIdAsc();
}
