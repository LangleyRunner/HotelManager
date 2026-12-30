package com.hotelmanager.backend;

import com.hotelmanager.backend.model.Habitacion;
import com.hotelmanager.backend.model.Usuario;
import com.hotelmanager.backend.repository.HabitacionRepository;
import com.hotelmanager.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;

import java.math.BigDecimal;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:hotelmanager_reservas_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
// Real HTTP/JPA tests use no mocks; do not attach an instrumentation agent.
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
    mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
@org.junit.jupiter.api.Timeout(60)
class ReservaIntegrationTests {
    static final String TEST_PASSWORD = UUID.randomUUID().toString();
    @DynamicPropertySource static void secrets(DynamicPropertyRegistry r) {
        r.add("ADMIN_PASSWORD", () -> TEST_PASSWORD);
    }

    @LocalServerPort int port;
    @Autowired UsuarioRepository users;
    @Autowired HabitacionRepository habitaciones;
    @Autowired PasswordEncoder encoder;
    HttpClient client;

    @BeforeEach void setup() {
        client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    HttpResponse<String> send(String path, String method, String body, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) request.header("X-CSRF-TOKEN", token);
        if (body != null) request.header("Content-Type",
            path.equals("/login") ? "application/x-www-form-urlencoded" : "application/json");
        return client.send(request.method(method, body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    String csrf() throws Exception {
        var response = send("/api/csrf", "GET", null, null);
        assertEquals(200, response.statusCode());
        var matcher = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(response.body());
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    String login() throws Exception { return login("admin", TEST_PASSWORD); }
    String login(String username, String password) throws Exception {
        var response = send("/login", "POST",
            "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8)
                + "&_csrf=" + URLEncoder.encode(csrf(), StandardCharsets.UTF_8), null);
        assertEquals(302, response.statusCode());
        assertFalse(response.headers().firstValue("Location").orElse("").contains("error"));
        return csrf();
    }

    long idOf(HttpResponse<String> response) {
        return tools.jackson.databind.json.JsonMapper.builder().build()
            .readTree(response.body()).get("id").asLong();
    }


    long hotel(String token) throws Exception {
        var r=send("/api/hoteles","POST",hotelData("Hotel "+UUID.randomUUID()),token);
        assertEquals(201,r.statusCode(),r.body());return idOf(r);
    }
    String hotelData(String name){return "{\"nombre\":\""+name+"\",\"direccion\":\"Av. Central 10\",\"ciudad\":\"Quito\"}";}
    long piso(String token,long hotel) throws Exception {
        var r=send("/api/pisos","POST",floorData(hotel,"Primer piso"),token);
        assertEquals(201,r.statusCode(),r.body());return idOf(r);
    }
    String floorData(long hotel,String name){return "{\"hotelId\":"+hotel+",\"nombre\":\""+name+"\"}";}
    String room(long hotel,long floor,int number){return """
        {"hotelId":%d,"pisoId":%d,"numero":%d,"tipo":"Doble","capacidad":2,
         "precio":55.00,"disponible":true,"estadoOperativo":"HABILITADA"}
        """.formatted(hotel,floor,number).replaceAll("\\s+","");}


    @Autowired com.hotelmanager.backend.repository.ReservaRepository reservas;
    static final java.time.LocalDate ENTRADA=java.time.LocalDate.now(java.time.ZoneId.of("America/Guayaquil")).plusDays(30);
    String date(int offset){return ENTRADA.plusDays(offset).toString();}
    tools.jackson.databind.JsonNode json(HttpResponse<String> r){return tools.jackson.databind.json.JsonMapper.builder().build().readTree(r.body());}
    String propuesta(Long hotel,int guests,boolean split,int start,int end){return """
        {"hotelId":%s,"cantidadHuespedes":%d,"permitirVariosHoteles":%s,"fechaEntrada":"%s","fechaSalida":"%s"}
        """.formatted(hotel==null?"null":hotel.toString(),guests,split,date(start),date(end));}
    long crearHabitacion(String t,long hotel,long floor,int number,int cap,int price) throws Exception {
        var r=send("/api/habitaciones","POST",room(hotel,floor,number).replace("\"capacidad\":2","\"capacidad\":"+cap).replace("55.00",price+".00"),t);assertEquals(201,r.statusCode(),r.body());return idOf(r);
    }
    String confirmacion(UUID key,String nombre,List<Long> ids,int guests,boolean split,int start,int end,int price){return """
        {"claveConfirmacion":"%s","nombreGrupo":"%s","habitacionIds":%s,"cantidadHuespedes":%d,
        "permitirVariosHoteles":%s,"fechaEntrada":"%s","fechaSalida":"%s","precioCotizadoNoche":%d}
        """.formatted(key,nombre,ids.toString(),guests,split,date(start),date(end),price);}
    HttpResponse<String> confirmar(String t,List<Long> ids,int guests,boolean split,int start,int end,int price) throws Exception {
        return send("/api/reservas","POST",confirmacion(UUID.randomUUID(),"Grupo prueba",ids,guests,split,start,end,price),t);
    }
    @Test void proposalConfirmationCapacityAndCancellationUseWholeRooms() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h);long a=crearHabitacion(t,h,p,401,2,50);crearHabitacion(t,h,p,402,3,70);
        var propuesta=send("/api/asignaciones/proponer","POST",propuesta(h,1,false,0,3),t);assertEquals(200,propuesta.statusCode(),propuesta.body());
        assertEquals(2,json(propuesta).get("capacidadAsignada").asInt());assertEquals(150,json(propuesta).get("totalEstancia").asInt());
        var r=confirmar(t,List.of(a),1,false,0,3,50);assertEquals(201,r.statusCode(),r.body());long id=idOf(r);
        var capacidad=send("/api/capacidad?hotelId="+h+"&entrada="+date(0)+"&salida="+date(3),"GET",null,null);
        assertEquals(200,capacidad.statusCode());assertEquals(5,json(capacidad).get("capacidadHabilitada").asInt());assertEquals(2,json(capacidad).get("capacidadComprometida").asInt());assertEquals(3,json(capacidad).get("capacidadDisponible").asInt());
        var cancelled=send("/api/reservas/"+id+"/cancelar","POST",null,t);assertEquals(200,cancelled.statusCode(),cancelled.body());
        assertEquals("CANCELADA",json(cancelled).get("estado").asText());assertEquals(200,send("/api/reservas/"+id+"/cancelar","POST",null,t).statusCode());
        assertEquals(5,json(send("/api/capacidad?hotelId="+h+"&entrada="+date(0)+"&salida="+date(3),"GET",null,null)).get("capacidadDisponible").asInt());
        assertEquals(409,send("/api/habitaciones/"+a,"DELETE",null,t).statusCode());
        assertTrue(send("/api/reservas?hotelId="+h,"GET",null,null).body().contains("CANCELADA"));
    }
    @Test void intervalOverlapIsExclusiveAtCheckoutAndCancelledDoesNotBlock() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h),r=crearHabitacion(t,h,p,403,2,50);
        var first=confirmar(t,List.of(r),2,false,5,8,50);assertEquals(201,first.statusCode());
        for(int[] range:new int[][]{{5,8},{6,7},{4,9},{4,6},{7,10}})assertEquals(409,confirmar(t,List.of(r),2,false,range[0],range[1],50).statusCode());
        assertEquals(201,confirmar(t,List.of(r),2,false,8,10,50).statusCode());assertEquals(201,confirmar(t,List.of(r),2,false,3,5,50).statusCode());
        assertEquals(200,send("/api/reservas/"+idOf(first)+"/cancelar","POST",null,t).statusCode());assertEquals(201,confirmar(t,List.of(r),2,false,5,8,50).statusCode());
    }
    @Test void dateCapacitySecurityAndPayloadValidationRejectBeforeSaving() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h),r=crearHabitacion(t,h,p,404,2,50);long before=reservas.count();
        assertEquals(400,send("/api/asignaciones/proponer","POST",propuesta(h,0,false,0,2),t).statusCode());
        assertEquals(400,send("/api/asignaciones/proponer","POST",propuesta(h,201,false,0,2),t).statusCode());
        assertEquals(400,send("/api/asignaciones/proponer","POST",propuesta(h,1,false,2,2),t).statusCode());
        assertEquals(400,send("/api/asignaciones/proponer","POST",propuesta(h,1,false,-40,-35),t).statusCode());
        assertEquals(400,send("/api/asignaciones/proponer","POST",propuesta(h,1,false,0,366),t).statusCode());
        assertEquals(400,confirmar(t,List.of(r,r),2,false,0,2,100).statusCode());assertEquals(400,confirmar(t,List.of(r),3,false,0,2,50).statusCode());
        assertEquals(404,confirmar(t,List.of(99999999L),1,false,0,2,50).statusCode());assertEquals(409,confirmar(t,List.of(r),1,false,0,2,10).statusCode());
        assertEquals(403,send("/api/reservas","POST",confirmacion(UUID.randomUUID(),"Grupo",List.of(r),1,false,0,2,50),null).statusCode());
        assertEquals(before,reservas.count());
        send("/logout","POST",null,t);assertEquals(401,send("/api/reservas","GET",null,null).statusCode());
        String anon=csrf();assertEquals(401,send("/api/asignaciones/proponer","POST",propuesta(h,1,false,0,2),anon).statusCode());
    }
    @Test void unavailableMaintenanceAndUnconfiguredRoomsAreExcluded() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h);crearHabitacion(t,h,p,405,2,50);
        long manual=crearHabitacion(t,h,p,406,3,60),maintenance=crearHabitacion(t,h,p,407,4,70);
        assertEquals(200,send("/api/habitaciones/"+manual,"PUT",room(h,p,406).replace("\"capacidad\":2","\"capacidad\":3").replace("55.00","60.00").replace("\"disponible\":true","\"disponible\":false"),t).statusCode());
        assertEquals(200,send("/api/habitaciones/"+maintenance,"PUT",room(h,p,407).replace("\"capacidad\":2","\"capacidad\":4").replace("55.00","70.00").replace("HABILITADA","MANTENIMIENTO"),t).statusCode());
        var result=send("/api/asignaciones/proponer","POST",propuesta(h,3,false,0,2),t);assertEquals(200,result.statusCode());assertFalse(json(result).get("encontrada").asBoolean());
        var c=json(send("/api/capacidad?hotelId="+h+"&entrada="+date(0)+"&salida="+date(2),"GET",null,null));assertEquals(5,c.get("capacidadHabilitada").asInt());assertEquals(3,c.get("capacidadNoDisponibleManual").asInt());assertEquals(2,c.get("capacidadDisponible").asInt());
    }
    @Test void confirmationIsAtomicAndIdempotentAndProtectsBookedRooms() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h),a=crearHabitacion(t,h,p,408,2,50),b=crearHabitacion(t,h,p,409,2,50);
        assertEquals(201,confirmar(t,List.of(b),2,false,0,3,50).statusCode());
        assertEquals(409,confirmar(t,List.of(a,b),4,false,0,3,100).statusCode());
        var other=confirmar(t,List.of(a),2,false,0,3,50);assertEquals(201,other.statusCode(),other.body());
        assertEquals(409,send("/api/habitaciones/"+a,"PUT",room(h,p,408).replace("55.00","50.00").replace("HABILITADA","MANTENIMIENTO"),t).statusCode());
        assertEquals(200,send("/api/habitaciones/"+a,"PUT",room(h,p,408).replace("55.00","65.00"),t).statusCode());
        var history=json(send("/api/reservas?hotelId="+h,"GET",null,null));var snapshot=java.util.stream.StreamSupport.stream(history.spliterator(),false).filter(n->n.get("id").asLong()==idOf(other)).findFirst().orElseThrow();
        assertEquals(0,new BigDecimal("50").compareTo(snapshot.get("precioNoche").decimalValue()));
        assertEquals(150,snapshot.get("totalEstancia").asInt());
        UUID key=UUID.randomUUID();String body=confirmacion(key,"Idempotente",List.of(a),2,false,4,6,65);
        long before=reservas.count();var first=send("/api/reservas","POST",body,t);var retry=send("/api/reservas","POST",body,t);
        assertEquals(201,first.statusCode(),first.body());assertEquals(201,retry.statusCode());assertEquals(idOf(first),idOf(retry));assertEquals(before+1,reservas.count());
        assertEquals(409,send("/api/reservas","POST",body.replace("Idempotente","Otro grupo"),t).statusCode());
    }
    @Test void concurrentConfirmationOnlyOneCanTakeTheSameRoom() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h),r=crearHabitacion(t,h,p,410,2,50);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<HttpResponse<String>> task=()->{gate.await();return confirmar(t,List.of(r),2,false,0,3,50);};
        var a=pool.submit(task);var b=pool.submit(task);gate.countDown();
        try{var x=a.get(20,java.util.concurrent.TimeUnit.SECONDS);var y=b.get(20,java.util.concurrent.TimeUnit.SECONDS);assertTrue((x.statusCode()==201&&y.statusCode()==409)||(x.statusCode()==409&&y.statusCode()==201),x.body()+y.body());}finally{pool.shutdownNow();}
    }

    @Test void splittingRequiresPermissionAndCancellationReleasesEachHotel() throws Exception {
        String t=login();long a=hotel(t),b=hotel(t),pa=piso(t,a),pb=piso(t,b);
        long ra=crearHabitacion(t,a,pa,501,3,40),rb=crearHabitacion(t,b,pb,501,3,60);
        assertEquals(400,confirmar(t,List.of(ra,rb),5,false,0,2,100).statusCode());
        var created=confirmar(t,List.of(ra,rb),5,true,0,2,100);assertEquals(201,created.statusCode(),created.body());
        assertEquals(6,json(created).get("capacidadAsignada").asInt());assertEquals(200,json(created).get("totalEstancia").asInt());
        for(long id:List.of(a,b)){
            assertEquals(3,json(send("/api/capacidad?hotelId="+id+"&entrada="+date(0)+"&salida="+date(2),"GET",null,null)).get("capacidadComprometida").asInt());
            assertEquals(1,json(send("/api/reservas?hotelId="+id,"GET",null,null)).size());
        }
        assertEquals(200,send("/api/reservas/"+idOf(created)+"/cancelar","POST",null,t).statusCode());
        for(long id:List.of(a,b))assertEquals(3,json(send("/api/capacidad?hotelId="+id+"&entrada="+date(0)+"&salida="+date(2),"GET",null,null)).get("capacidadDisponible").asInt());
    }

    @Test void nonAdminCannotReadOrCreateReservations() throws Exception {
        Usuario u=new Usuario();u.setUsername("reserva-limited-"+UUID.randomUUID());u.setPassword(encoder.encode(TEST_PASSWORD));u.setRol("USER");users.saveAndFlush(u);
        try{String t=login(u.getUsername(),TEST_PASSWORD);assertEquals(403,send("/api/reservas","GET",null,null).statusCode());
            assertEquals(403,send("/api/asignaciones/proponer","POST",propuesta(null,2,false,0,2),t).statusCode());
            assertEquals(403,send("/api/reservas","POST","{}",t).statusCode());
        }finally{users.deleteById(u.getId());}
    }
}
