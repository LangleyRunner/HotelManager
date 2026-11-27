
package com.hotelmanager.backend;
import com.hotelmanager.backend.model.*;
import com.hotelmanager.backend.repository.*;
import com.hotelmanager.backend.service.MultiHotelMigration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
 "spring.datasource.url=jdbc:h2:mem:legacy_multi;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=update","spring.sql.init.mode=always","spring.sql.init.schema-locations=classpath:legacy-multihotel.sql",
 "ADMIN_PASSWORD=temporary-test-migration"
})
@TestExecutionListeners(listeners=DependencyInjectionTestExecutionListener.class,mergeMode=TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
@org.junit.jupiter.api.Timeout(60)
class MultiHotelMigrationTests {
 @Autowired HotelRepository hoteles; @Autowired PisoRepository pisos; @Autowired HabitacionRepository habitaciones;
 @Autowired MultiHotelMigration migration; @Autowired JdbcTemplate jdbc;
 @Test void legacyDataAndArchivedBlocksSurviveAndGlobalUniqueConstraintsAreReplaced() throws Exception {
    var room=habitaciones.findById(500L).orElseThrow();var orphan=habitaciones.findById(501L).orElseThrow();
    long initial=room.getHotel().getId();assertEquals("Hotel principal",room.getHotel().getNombre());
    assertEquals(initial,room.getPiso().getHotel().getId());assertEquals(initial,orphan.getHotel().getId());
    assertEquals(new BigDecimal("50.00"),room.getPrecio());assertEquals(101,room.getNumero());assertEquals(2,room.getCapacidad());
    assertNull(orphan.getPiso());assertNull(orphan.getCapacidad());
    assertEquals("Archivo conservado",jdbc.queryForObject("SELECT motivo FROM bloqueos_habitacion WHERE id=500",String.class));
    long before=hoteles.count();migration.run();migration.run();assertEquals(before,hoteles.count());
    Hotel other=new Hotel();other.setNombre("Otro hotel");other.setDireccion("Calle 2");other.setCiudad("Cuenca");other=hoteles.saveAndFlush(other);
    Piso floor=new Piso();floor.setHotel(other);floor.setNombre("Primer piso");floor=pisos.saveAndFlush(floor);
    Habitacion sameNumber=new Habitacion();sameNumber.setHotel(other);sameNumber.setPiso(floor);sameNumber.setNumero(101);sameNumber.setTipo("Doble");sameNumber.setPrecio(new BigDecimal("40.00"));sameNumber.setCapacidad(2);sameNumber.setEstadoOperativo(EstadoOperativo.HABILITADA);
    habitaciones.saveAndFlush(sameNumber);
    assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM habitaciones WHERE numero=101",Integer.class));
    assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("INSERT INTO habitaciones(numero,tipo,precio,disponible,hotel_id,piso_id) VALUES(101,'Doble',10,TRUE,?,?)",initial,500L));
    assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("DELETE FROM habitaciones WHERE id=500"));
 }
}
