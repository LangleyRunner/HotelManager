# HotelManager

HotelManager permite administrar varios hoteles, sus pisos y sus habitaciones desde una misma cuenta de administrador.

## Qué incluye

- Registro, consulta, edición y eliminación de hoteles, pisos y habitaciones.
- Selector de hotel para consultar sus catálogos e indicadores por separado.
- Capacidad, tarifa, disponibilidad actual y estado operativo de las habitaciones.
- Inicio de sesión, rol ADMIN, contraseñas BCrypt y protección CSRF.

La relación principal es **Hotel → Pisos → Habitaciones**. Los hoteles guardan nombre, dirección y ciudad. Una habitación pertenece a un piso y queda vinculada al mismo hotel para controlar su numeración.

## Core de asignación

El core busca cómo alojar a un grupo según la capacidad, las fechas, el hotel seleccionado y el permiso para repartirlo entre hoteles.

Ahora incluye reservas por fechas y un algoritmo que propone habitaciones completas para alojar al grupo. Primero intenta un solo hotel; si se autoriza, puede repartir entre varios. La propuesta se revisa y se confirma explícitamente antes de ocupar capacidad.

## Validaciones

El backend comprueba que la capacidad sea un entero mayor que cero y que la tarifa sea positiva. También exige un hotel y un piso existentes y comprueba que el piso pertenezca al hotel recibido.

Una habitación 101 puede existir en dos hoteles diferentes, pero no repetirse dentro del mismo hotel, aunque se cambie de piso. Los nombres de pisos también son únicos dentro de cada hotel, sin distinguir mayúsculas. Las escrituras se coordinan por hotel para rechazar duplicados incluso con solicitudes simultáneas; la base de datos también tiene restricciones compuestas.

No se puede eliminar un hotel con pisos o habitaciones ni un piso con habitaciones. Para evitar cambios accidentales, no se trasladan pisos ni habitaciones entre hoteles desde los formularios de edición. El administrador tiene acceso a todos los hoteles: el selector organiza los datos, no representa cuentas privadas independientes.

## Datos anteriores

Al arrancar esta versión, los pisos y habitaciones anteriores se asignan a **Hotel principal**. Su dirección y ciudad quedan como “Pendiente de completar” hasta que el administrador ingrese los datos reales. Las habitaciones anteriores sin piso o capacidad siguen pendientes de configurar; no se les inventan estos datos.

La migración cambia la numeración única global por numeración única dentro de cada hotel y puede ejecutarse varias veces sin duplicar los datos ya migrados.

La funcionalidad de bloqueos fue retirada de la pantalla y del backend. Si existe la tabla anterior de bloqueos, sus registros se conservan sin utilizarse. No se borra esa tabla automáticamente. Una habitación todavía referenciada por ese historial no podrá borrarse hasta que se revise su conservación; esto no impide editarla.

## Tecnologías y organización

Java 25, Spring Boot 4.1.1, Spring Security, Spring Data JPA, Hibernate, PostgreSQL, Maven, HTML, CSS, JavaScript y Docker.

- `model`: Hotel, Piso, Habitacion y Usuario.
- `controller`: API y DTO con validaciones.
- `service`: reglas del negocio y migración de datos anteriores.
- `repository`: consultas a la base de datos.
- `security`: autenticación y permisos.
- `backend/src/main/resources/static`: interfaz actual.

La carpeta frontend conserva el proyecto inicial de Ext JS; la interfaz actual se sirve desde el backend.

## Ejecución local

Necesitas Java 25, PowerShell y PostgreSQL.

```powershell
git clone https://github.com/LangleyRunner/HotelManager.git
cd HotelManager
powershell -NoProfile -ExecutionPolicy Bypass -File .\Maven.ps1 verify
powershell -NoProfile -ExecutionPolicy Bypass -File .\Start-HotelManager.ps1 -Port 8081
```

Abre http://localhost:8081/login.html y utiliza el usuario admin. El lanzador pide las contraseñas sin guardarlas en archivos. ADMIN_PASSWORD crea el administrador si falta y no cambia una contraseña ya registrada.

Se pueden configurar DB_URL, DB_USER y DB_PASSWORD, o DB_HOST, DB_PORT y DB_NAME. El servidor usa PORT o SERVER_PORT. El arranque incorpora los cambios de esquema y migra los datos anteriores; haz una copia de la base antes de actualizar un entorno con datos importantes.

Para comprobar el CRUD con registros temporales y persistencia después de reiniciar:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Start-HotelManager.ps1 -Verify -Port 8081
```

## API

- GET/POST /api/hoteles; GET/PUT/DELETE /api/hoteles/{id}.
- GET /api/pisos?hotelId={id}; POST /api/pisos; GET/PUT/DELETE /api/pisos/{id}.
- GET /api/habitaciones?hotelId={id}; POST /api/habitaciones; GET/PUT/DELETE /api/habitaciones/{id}.

Las escrituras de pisos incluyen hotelId. Las de habitaciones incluyen hotelId y pisoId. Los listados de pisos y habitaciones requieren hotelId para evitar mezclar catálogos.

## Despliegue

El Dockerfile y render.yaml configuran el despliegue con PostgreSQL. Enlace del servicio: https://hotelmanager-rnt3.onrender.com/login.html . Los cambios deben desplegarse en Render para aparecer allí; el estado de una versión nueva se comprueba en el panel. /health devuelve UP solo después de completar el arranque y conectar con la base.

## Autor

[LangleyRunner](https://github.com/LangleyRunner)

El proyecto todavía no tiene una licencia definida.

## Reservas y consulta de capacidad

En “Asignación y capacidad”, indica entrada, salida y número de huéspedes. Puedes limitar la búsqueda a un hotel o comparar todos. La salida libera la habitación ese mismo día: una estancia del 10 al 12 no impide una entrada el 12. Se utiliza la fecha de Ecuador (America/Guayaquil) para validar la entrada. Se admiten grupos de 1 a 200 personas y estancias de hasta 365 noches.

El algoritmo usa programación dinámica por hotel y luego combina los hoteles. Prioriza: menos hoteles, menor capacidad sobrante, menor tarifa total por noche y menos habitaciones. Los empates finales se resuelven por ID para obtener resultados reproducibles. Una habitación nunca se divide entre grupos ni se repite en una propuesta. La solución se compara en las pruebas con una enumeración exhaustiva de catálogos pequeños.

Se excluyen habitaciones en mantenimiento, marcadas manualmente como no disponibles, con datos incompletos o con una reserva activa que coincida en alguna noche. La selección debe permanecer libre durante todo el periodo; no se cambian habitaciones a mitad de una estancia. La disponibilidad manual no se modifica automáticamente al reservar.

La propuesta no aparta habitaciones. Al confirmar, el servidor bloquea temporalmente los hoteles implicados en orden de ID y vuelve a verificar fechas, capacidad, tarifas, estado y cruces antes de guardar una sola transacción. Si algo cambió, responde 409 y hay que volver a buscar. Una clave de confirmación evita crear dos reservas si se reenvía la misma operación.

Una habitación doble reservada para una persona compromete dos plazas completas. La consulta de capacidad distingue plazas habilitadas, comprometidas por reservas, no disponibles manualmente y disponibles durante todo el periodo. Los cruces se comprueban con entradaExistente < salidaSolicitada y salidaExistente > entradaSolicitada. Si hay varias reservas sucesivas de una habitación en el intervalo, su capacidad se cuenta una sola vez. No es una suma de plazas por noche ni un porcentaje de ocupación diario.

Se agregan las tablas reservas y reserva_habitaciones. La segunda relaciona cada reserva con sus habitaciones y guarda la capacidad y tarifa por noche al confirmar. Cancelar cambia el estado a CANCELADA y libera sus habitaciones sin borrar el historial. No se pueden eliminar habitaciones con historial. Las habitaciones con estancias activas no finalizadas no permiten cambiar capacidad, piso, estado operativo ni disponibilidad manual; sí puede cambiarse la tarifa para propuestas posteriores, conservando la anterior en la reserva.

Las tarifas mostradas son importes de alojamiento de las habitaciones por noche multiplicados por las noches; esta función no procesa pagos.

Endpoints nuevos (rol ADMIN y CSRF en modificaciones):

- POST /api/asignaciones/proponer: fechaEntrada, fechaSalida, cantidadHuespedes, hotelId opcional y permitirVariosHoteles.
- GET /api/capacidad?hotelId={id}&entrada=AAAA-MM-DD&salida=AAAA-MM-DD.
- POST /api/reservas: claveConfirmacion UUID, nombreGrupo, fechas, cantidadHuespedes, permitirVariosHoteles, habitacionIds y precioCotizadoNoche. El precio enviado solo se compara con el calculado en el servidor.
- GET /api/reservas?hotelId={id}&pagina=0: historial, filtro opcional, 50 registros por página.
- POST /api/reservas/{id}/cancelar.

La búsqueda admite hasta 1000 habitaciones candidatas y 50 hoteles; para catálogos mayores solicita seleccionar un hotel (422). La preferencia de piso, el reparto individual de personas en camas y los pagos no forman parte de esta versión.

Archivos principales para estudiar: AsignacionAlgorithm.java contiene el cálculo; ReservaService.java comprueba disponibilidad y confirma; ReservaController.java expone la API; core.js conecta el formulario con estas operaciones.

Verificación de esta implementación: Maven verify completado con 21 pruebas sin fallos, usando bases H2 temporales; incluye pruebas del algoritmo frente a búsqueda exhaustiva, HTTP/JPA, permisos, fechas, concurrencia, historial y migración anterior. La interfaz se comprobó con DOM y solicitudes al servidor real en un entorno temporal. Esto no sustituye la comprobación del despliegue en PostgreSQL de Render.
