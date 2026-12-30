package com.hotelmanager.backend.service;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

/** Exact bounded dynamic programming; rooms are indivisible and hotel groups are processed once. */
@Component
public class AsignacionAlgorithm {
    public record Candidata(Long id,Long hotelId,String hotel,String ciudad,Long pisoId,String piso,
                            Integer numero,int capacidad,BigDecimal precioNoche) {}
    public record Plan(List<Candidata> habitaciones,long capacidad,BigDecimal precioNoche,int hoteles) {
        public Plan { habitaciones=List.copyOf(habitaciones); }
    }
    private Plan vacio(){return new Plan(List.of(),0,BigDecimal.ZERO,0);}
    private Plan agregar(Plan a,Candidata h){
        List<Candidata> lista=new ArrayList<>(a.habitaciones());lista.add(h);
        return new Plan(lista,a.capacidad()+h.capacidad(),a.precioNoche().add(h.precioNoche()),1);
    }
    private Plan combinar(Plan a,Plan b){
        List<Candidata> lista=new ArrayList<>(a.habitaciones());lista.addAll(b.habitaciones());
        return new Plan(lista,a.capacidad()+b.capacidad(),a.precioNoche().add(b.precioNoche()),a.hoteles()+1);
    }
    private int comparar(Plan a,Plan b){
        int c=Integer.compare(a.hoteles(),b.hoteles());if(c!=0)return c;
        c=Long.compare(a.capacidad(),b.capacidad());if(c!=0)return c;
        c=a.precioNoche().compareTo(b.precioNoche());if(c!=0)return c;
        c=Integer.compare(a.habitaciones().size(),b.habitaciones().size());if(c!=0)return c;
        var x=a.habitaciones().stream().map(Candidata::id).sorted().toList();
        var y=b.habitaciones().stream().map(Candidata::id).sorted().toList();
        for(int i=0;i<x.size();i++){c=Long.compare(x.get(i),y.get(i));if(c!=0)return c;}return 0;
    }
    private void conservar(Plan[] dp,int posicion,Plan plan){
        if(dp[posicion]==null||comparar(plan,dp[posicion])<0)dp[posicion]=plan;
    }
    private Plan[] porHotel(List<Candidata> habitaciones,int objetivo){
        Plan[] dp=new Plan[objetivo+1];dp[0]=vacio();
        for(Candidata h:habitaciones){
            Plan[] anterior=dp.clone();
            for(int plazas=0;plazas<objetivo;plazas++)if(anterior[plazas]!=null){
                Plan siguiente=agregar(anterior[plazas],h);
                conservar(dp,(int)Math.min(objetivo,siguiente.capacidad()),siguiente);
            }
        }return dp;
    }
    public Optional<Plan> buscar(List<Candidata> candidatas,int objetivo,boolean permitirVarios){
        if(objetivo<1||objetivo>200)throw new IllegalArgumentException("El grupo debe tener de 1 a 200 huéspedes");
        Map<Long,List<Candidata>> grupos=new TreeMap<>();
        for(Candidata c:candidatas){if(c.capacidad()<1||c.precioNoche().signum()<=0)throw new IllegalArgumentException("Habitación inválida");grupos.computeIfAbsent(c.hotelId(),k->new ArrayList<>()).add(c);}
        Plan[] global=new Plan[objetivo+1];global[0]=vacio();Plan mejorUnHotel=null;
        for(List<Candidata> grupo:grupos.values()){
            grupo.sort(Comparator.comparing(Candidata::id));Plan[] opciones=porHotel(grupo,objetivo);
            if(opciones[objetivo]!=null&&(mejorUnHotel==null||comparar(opciones[objetivo],mejorUnHotel)<0))mejorUnHotel=opciones[objetivo];
            if(!permitirVarios)continue;
            Plan[] anterior=global.clone();
            for(int plazas=0;plazas<objetivo;plazas++)if(anterior[plazas]!=null){
                for(int aporte=1;aporte<=objetivo;aporte++)if(opciones[aporte]!=null){
                    Plan plan=combinar(anterior[plazas],opciones[aporte]);
                    conservar(global,(int)Math.min(objetivo,plan.capacidad()),plan);
                }
            }
        }
        if(mejorUnHotel!=null)return Optional.of(mejorUnHotel);
        return permitirVarios?Optional.ofNullable(global[objetivo]):Optional.empty();
    }
}
