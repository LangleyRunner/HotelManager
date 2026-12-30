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
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:hotelmanager_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
// Real HTTP/JPA tests use no mocks; do not attach an instrumentation agent.
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
    mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
@org.junit.jupiter.api.Timeout(60)
class BackendApplicationTests {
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

    @Test void authenticationRolesCsrfAndBcrypt() throws Exception {
        for(String path:new String[]{"/api/hoteles","/api/pisos?hotelId=1","/api/habitaciones?hotelId=1"})
            assertEquals(401,send(path,"GET",null,null).statusCode());
        assertEquals(302,send("/","GET",null,null).statusCode());
        assertEquals(200,send("/health","GET",null,null).statusCode());
        assertEquals(200,send("/login.html","GET",null,null).statusCode());
        var user=users.findByUsername("admin").orElseThrow();assertTrue(encoder.matches(TEST_PASSWORD,user.getPassword()));assertTrue(user.getPassword().startsWith("$2"));
        String token=login();
        assertEquals(403,send("/api/hoteles","POST",hotelData("No CSRF"),null).statusCode());
        assertEquals(403,send("/api/pisos","POST","{}",null).statusCode());
        assertEquals(403,send("/api/habitaciones","POST","{}",null).statusCode());
        assertEquals(302,send("/logout","POST",null,token).statusCode());
        assertEquals(401,send("/api/hoteles","GET",null,null).statusCode());
    }
    @Test void loginAliasRedirectsAndKeepsPostAuthenticationProtected() throws Exception {
        var page = send("/login", "GET", null, null);
        assertEquals(302, page.statusCode());
        assertEquals("/login.html", URI.create(page.headers().firstValue("Location").orElseThrow()).getPath());
        assertEquals(200, send("/login.html", "GET", null, null).statusCode());
        assertEquals(403, send("/login", "POST", "username=admin&password=incorrecta", null).statusCode());
        var failed = send("/login", "POST", "username=admin&password=incorrecta&_csrf="
            + URLEncoder.encode(csrf(), StandardCharsets.UTF_8), null);
        assertEquals(302, failed.statusCode());
        assertTrue(failed.headers().firstValue("Location").orElseThrow().endsWith("/login.html?error"));
        login();
        assertEquals(200, send("/", "GET", null, null).statusCode());
    }
    @Test void nonAdminCannotManageHotelsOrTheirCatalogs() throws Exception {
        Usuario u=new Usuario();u.setUsername("limited-"+UUID.randomUUID());u.setPassword(encoder.encode(TEST_PASSWORD));u.setRol("USER");users.saveAndFlush(u);
        try{String t=login(u.getUsername(),TEST_PASSWORD);for(String p:new String[]{"/api/hoteles","/api/pisos","/api/habitaciones"}){
            assertEquals(403,send(p,"GET",null,null).statusCode());assertEquals(403,send(p,"POST","{}",t).statusCode());
        }}finally{users.deleteById(u.getId());}
    }
    @Test void hotelCrudAndRequiredFields() throws Exception {
        String t=login();long h=hotel(t);String p="/api/hoteles/"+h;
        assertEquals(400,send("/api/hoteles","POST","{}",t).statusCode());
        assertEquals(400,send(p,"PUT",hotelData("  "),t).statusCode());
        assertEquals(200,send(p,"PUT",hotelData("Hotel Renombrado"),t).statusCode());
        assertTrue(send(p,"GET",null,null).body().contains("Hotel Renombrado"));
        assertEquals(200,send("/api/hoteles","GET",null,null).statusCode());
        assertEquals(204,send(p,"DELETE",null,t).statusCode());assertEquals(404,send(p,"GET",null,null).statusCode());
    }
    @Test void floorsAndNumbersAreUniqueOnlyWithinEachHotel() throws Exception {
        String t=login();long a=hotel(t),b=hotel(t),pa=piso(t,a),pb=piso(t,b);
        var first=send("/api/habitaciones","POST",room(a,pa,101),t);var second=send("/api/habitaciones","POST",room(b,pb,101),t);
        assertEquals(201,first.statusCode(),first.body());assertEquals(201,second.statusCode(),second.body());
        assertEquals(409,send("/api/habitaciones","POST",room(a,pa,101),t).statusCode());
        assertEquals(409,send("/api/pisos","POST",floorData(a,"primer piso"),t).statusCode());
        long other=pisoWithName(t,a,"Segundo piso");
        assertEquals(409,send("/api/habitaciones","POST",room(a,other,101),t).statusCode());
        var list=tools.jackson.databind.json.JsonMapper.builder().build().readTree(send("/api/habitaciones?hotelId="+a,"GET",null,null).body());
        assertEquals(1,list.size());assertEquals(a,list.get(0).get("hotel").get("id").asLong());
        var floors=tools.jackson.databind.json.JsonMapper.builder().build().readTree(send("/api/pisos?hotelId="+b,"GET",null,null).body());
        assertEquals(1,floors.size());assertEquals(pb,floors.get(0).get("id").asLong());
    }
    long pisoWithName(String t,long h,String name) throws Exception {var r=send("/api/pisos","POST",floorData(h,name),t);assertEquals(201,r.statusCode(),r.body());return idOf(r);}
    @Test void forgedHotelFloorPairsAndHotelTransfersAreRejected() throws Exception {
        String t=login();long a=hotel(t),b=hotel(t),pa=piso(t,a),pb=piso(t,b);long before=habitaciones.count();
        assertEquals(400,send("/api/habitaciones","POST",room(a,pb,110),t).statusCode());assertEquals(before,habitaciones.count());
        long r=idOf(send("/api/habitaciones","POST",room(a,pa,110),t));
        assertEquals(400,send("/api/habitaciones/"+r,"PUT",room(a,pb,110),t).statusCode());
        assertEquals(409,send("/api/habitaciones/"+r,"PUT",room(b,pb,110),t).statusCode());
        assertEquals(409,send("/api/pisos/"+pa,"PUT",floorData(b,"Movido"),t).statusCode());
        assertEquals(a,habitaciones.findById(r).orElseThrow().getHotel().getId());
    }
    @Test void capacityHotelAndFloorValidationHappensBeforeSaving() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h),before=habitaciones.count();
        for(String invalid:new String[]{room(h,p,111).replace("\"capacidad\":2","\"capacidad\":0"),room(h,p,111).replace("\"capacidad\":2","\"capacidad\":1.5"),
            room(h,p,111).replace("\"hotelId\":"+h,"\"hotelId\":null"),room(h,p,111).replace("\"precio\":55.00","\"precio\":0")}){
            assertEquals(400,send("/api/habitaciones","POST",invalid,t).statusCode());assertEquals(before,habitaciones.count());
        }
        assertEquals(404,send("/api/habitaciones","POST",room(99999999L,p,111),t).statusCode());
        assertEquals(404,send("/api/habitaciones","POST",room(h,99999999L,111),t).statusCode());
        assertEquals(400,send("/api/pisos","GET",null,null).statusCode());
        assertEquals(400,send("/api/habitaciones","GET",null,null).statusCode());
        assertEquals(404,send("/api/pisos?hotelId=99999999","GET",null,null).statusCode());
    }
    @Test void deletionProtectionAndRoomCrud() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h);var created=send("/api/habitaciones","POST",room(h,p,112),t);assertEquals(201,created.statusCode());String r="/api/habitaciones/"+idOf(created);
        assertEquals(409,send("/api/hoteles/"+h,"DELETE",null,t).statusCode());
        assertEquals(409,send("/api/pisos/"+p,"DELETE",null,t).statusCode());
        assertEquals(200,send(r,"PUT",room(h,p,112).replace("55.00","65.00").replace("HABILITADA","MANTENIMIENTO"),t).statusCode());
        assertTrue(send(r,"GET",null,null).body().contains("MANTENIMIENTO"));
        assertEquals(204,send(r,"DELETE",null,t).statusCode());assertEquals(404,send(r,"GET",null,null).statusCode());
        assertEquals(204,send("/api/pisos/"+p,"DELETE",null,t).statusCode());assertEquals(204,send("/api/hoteles/"+h,"DELETE",null,t).statusCode());
    }
    @Test void obsoleteBlockEndpointsAreRemoved() throws Exception {
        String t=login();for(String p:new String[]{"/api/bloqueos","/api/bloqueos/consulta?inicio=2027-01-01&fin=2027-01-03"})assertEquals(404,send(p,"GET",null,null).statusCode());
        assertEquals(404,send("/api/bloqueos","POST","{}",t).statusCode());
        String page=send("/","GET",null,null).body();assertFalse(page.contains("form-bloqueo"));assertTrue(page.contains("hotel-actual"));
    }
    @Test void simultaneousRoomNumberDuplicatesAreRejected() throws Exception {
        String t=login();long h=hotel(t),p=piso(t,h);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<HttpResponse<String>> task=()->{gate.await();return send("/api/habitaciones","POST",room(h,p,113),t);};
        var a=pool.submit(task);var b=pool.submit(task);gate.countDown();
        try{var x=a.get(20,java.util.concurrent.TimeUnit.SECONDS);var y=b.get(20,java.util.concurrent.TimeUnit.SECONDS);assertTrue((x.statusCode()==201&&y.statusCode()==409)||(x.statusCode()==409&&y.statusCode()==201),x.body()+y.body());}finally{pool.shutdownNow();}
    }
}
