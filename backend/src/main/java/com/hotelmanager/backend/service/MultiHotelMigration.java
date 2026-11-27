
package com.hotelmanager.backend.service;

import com.hotelmanager.backend.model.Hotel;
import com.hotelmanager.backend.repository.HotelRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Upgrade the previous single-hotel schema without deleting rooms or historical tables. */
@Component @Order(0)
public class MultiHotelMigration implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final HotelRepository hoteles;
    public MultiHotelMigration(JdbcTemplate jdbc,HotelRepository hoteles){this.jdbc=jdbc;this.hoteles=hoteles;}
    @Override @Transactional public void run(String... args){
        String product=jdbc.execute((ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        if("PostgreSQL".equals(product)) jdbc.execute("SELECT pg_advisory_xact_lock(684721035)");
        // Hibernate adds nullable references first, so existing rows remain valid during the upgrade.
        jdbc.update("UPDATE habitaciones SET hotel_id=(SELECT p.hotel_id FROM pisos p WHERE p.id=habitaciones.piso_id) WHERE hotel_id IS NULL AND piso_id IS NOT NULL");
        Long pendientes=jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM pisos WHERE hotel_id IS NULL)+(SELECT COUNT(*) FROM habitaciones WHERE hotel_id IS NULL)",Long.class);
        if(pendientes!=null && pendientes>0){
            Hotel inicial=new Hotel();inicial.setNombre("Hotel principal");
            inicial.setDireccion("Pendiente de completar");inicial.setCiudad("Pendiente de completar");
            inicial=hoteles.saveAndFlush(inicial);
            jdbc.update("UPDATE pisos SET hotel_id=? WHERE hotel_id IS NULL",inicial.getId());
            jdbc.update("UPDATE habitaciones SET hotel_id=(SELECT p.hotel_id FROM pisos p WHERE p.id=habitaciones.piso_id) WHERE hotel_id IS NULL AND piso_id IS NOT NULL");
            jdbc.update("UPDATE habitaciones SET hotel_id=? WHERE hotel_id IS NULL",inicial.getId());
        }
        quitarUnicoGlobal("pisos","nombre");
        quitarUnicoGlobal("habitaciones","numero");
        jdbc.execute("ALTER TABLE pisos ALTER COLUMN hotel_id SET NOT NULL");
        jdbc.execute("ALTER TABLE habitaciones ALTER COLUMN hotel_id SET NOT NULL");
    }
    private void quitarUnicoGlobal(String tabla,String columna){
        String schema=jdbc.execute((ConnectionCallback<String>) c -> c.getSchema());
        List<String> constraints=jdbc.queryForList("""
            SELECT tc.constraint_name
            FROM information_schema.table_constraints tc
            JOIN information_schema.key_column_usage kcu
              ON tc.constraint_name=kcu.constraint_name AND tc.constraint_schema=kcu.constraint_schema
              AND tc.table_name=kcu.table_name
            WHERE tc.constraint_type='UNIQUE' AND tc.table_schema=? AND LOWER(tc.table_name)=?
            GROUP BY tc.constraint_name
            HAVING COUNT(*)=1 AND LOWER(MIN(kcu.column_name))=?
            """,String.class,schema,tabla,columna);
        for(String constraint:constraints){
            String quote=Character.toString(34);
            jdbc.execute("ALTER TABLE "+tabla+" DROP CONSTRAINT "+quote+constraint.replace(quote,quote+quote)+quote);
        }
    }
}
