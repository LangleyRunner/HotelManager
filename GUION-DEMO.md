# Guion de demostración: varios hoteles

1. “HotelManager administra varios hoteles desde una misma cuenta. Esta administración alimentará el core de asignación de habitaciones a grupos. La asignación automática y las reservas todavía son una etapa posterior.”
2. Iniciar sesión. Mostrar el catálogo de hoteles y registrar nombre, dirección y ciudad. Si aparece Hotel principal con datos pendientes, explicar que conserva la información de la versión anterior.
3. “Selecciono el hotel que voy a administrar. Sus pisos, habitaciones e indicadores se cargan por separado.” Crear un piso en ese hotel.
4. “Para crear una habitación elijo el hotel y su piso en listas. El desplegable solo muestra pisos del hotel seleccionado y el servidor vuelve a comprobar esa relación.” Registrar número 101, tipo, capacidad, tarifa y estado operativo.
5. Crear otro hotel y un piso con el mismo nombre. Registrar también una habitación 101. Cambiar entre hoteles para mostrar que cada uno conserva sus datos.
6. Intentar repetir 101 dentro del mismo hotel. “El servidor rechaza el duplicado. La misma numeración se permite entre hoteles, pero no dentro de uno.”
7. Mostrar HabitacionRequest.java y HabitacionService.java. “La capacidad se valida con NotNull y Min(1). Antes de guardar también se compara el hotel del piso con el hotel recibido, incluso si se evita la interfaz.”
8. Editar una tarifa o marcar una habitación en mantenimiento, guardar y recargar para mostrar persistencia. Los bloqueos por fechas ya no forman parte de la aplicación.
9. Mostrar Hotel.java, Piso.java y Habitacion.java. “La relación es Hotel, Pisos y Habitaciones. Cada piso tiene un hotel y cada habitación tiene un piso del mismo hotel.”
10. Mostrar GitHub y el enlace público de Render cuando se confirme el despliegue de esta versión.

No mostrar contraseñas ni valores de variables secretas al grabar.
