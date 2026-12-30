
package com.hotelmanager.backend;
import com.hotelmanager.backend.service.AsignacionAlgorithm;
import com.hotelmanager.backend.service.AsignacionAlgorithm.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class AsignacionAlgorithmTests {
    private final AsignacionAlgorithm algoritmo=new AsignacionAlgorithm();
    private Candidata h(long id,long hotel,int cap,int precio){return new Candidata(id,hotel,"Hotel "+hotel,"Quito",hotel,"Primer piso",(int)id,cap,BigDecimal.valueOf(precio));}
    @Test void choosesExactCapacityThenPriceAndRoomCount(){
        var plan=algoritmo.buscar(List.of(h(1,1,6,10),h(2,1,4,30),h(3,1,4,20)),8,false).orElseThrow();
        assertEquals(8,plan.capacidad());assertEquals(Set.of(2L,3L),new HashSet<>(plan.habitaciones().stream().map(Candidata::id).toList()));
        var cheaper=algoritmo.buscar(List.of(h(1,1,4,40),h(2,1,2,15),h(3,1,2,15)),4,false).orElseThrow();assertEquals(new BigDecimal("30"),cheaper.precioNoche());
        var fewer=algoritmo.buscar(List.of(h(1,1,4,30),h(2,1,2,15),h(3,1,2,15)),4,false).orElseThrow();assertEquals(1,fewer.habitaciones().size());
    }
    @Test void prefersOneHotelAndNeverSplitsWithoutPermission(){
        var list=List.of(h(1,1,3,10),h(2,2,3,10));assertTrue(algoritmo.buscar(list,5,false).isEmpty());
        assertEquals(2,algoritmo.buscar(list,5,true).orElseThrow().hoteles());
        assertEquals(1,algoritmo.buscar(List.of(h(1,1,3,10),h(2,2,3,10),h(3,3,5,999)),5,true).orElseThrow().hoteles());
        assertTrue(algoritmo.buscar(list,7,true).isEmpty());
    }
    private int score(List<Candidata> a,List<Candidata> b){
        int c=Long.compare(a.stream().map(Candidata::hotelId).distinct().count(),b.stream().map(Candidata::hotelId).distinct().count());if(c!=0)return c;
        c=Long.compare(a.stream().mapToLong(Candidata::capacidad).sum(),b.stream().mapToLong(Candidata::capacidad).sum());if(c!=0)return c;
        c=a.stream().map(Candidata::precioNoche).reduce(BigDecimal.ZERO,BigDecimal::add).compareTo(b.stream().map(Candidata::precioNoche).reduce(BigDecimal.ZERO,BigDecimal::add));if(c!=0)return c;
        c=Integer.compare(a.size(),b.size());if(c!=0)return c;
        var x=a.stream().map(Candidata::id).sorted().toList();var y=b.stream().map(Candidata::id).sorted().toList();for(int i=0;i<x.size();i++){c=Long.compare(x.get(i),y.get(i));if(c!=0)return c;}return 0;
    }
    @Test void matchesExhaustiveSearchOnRandomSmallCatalogs(){
        Random random=new Random(72104);
        for(int trial=0;trial<100;trial++){
            List<Candidata> rooms=new ArrayList<>();for(int i=1;i<=9;i++)rooms.add(h(i,1+random.nextInt(3),1+random.nextInt(6),1+random.nextInt(30)));
            int guests=1+random.nextInt(18);
            for(boolean split:new boolean[]{false,true}){
                List<Candidata> best=null;
                for(int mask=1;mask<(1<<rooms.size());mask++){
                    List<Candidata> selected=new ArrayList<>();for(int i=0;i<rooms.size();i++)if((mask&(1<<i))!=0)selected.add(rooms.get(i));
                    if(selected.stream().mapToLong(Candidata::capacidad).sum()<guests||(!split&&selected.stream().map(Candidata::hotelId).distinct().count()>1))continue;
                    if(best==null||score(selected,best)<0)best=selected;
                }
                var actual=algoritmo.buscar(rooms,guests,split);assertEquals(best!=null,actual.isPresent());
                if(best!=null)assertEquals(0,score(best,actual.orElseThrow().habitaciones()),"El algoritmo debe elegir el óptimo exacto");
            }
        }
    }
}
