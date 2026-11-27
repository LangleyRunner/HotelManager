# Verificación de la administración MVC — 5 de noviembre de 2026

- Maven verify: BUILD SUCCESS. 7 pruebas, 0 fallos, 0 errores.
- Pruebas HTTP reales con Spring Boot y H2: capacidad cero, negativa, nula y fraccionaria rechazada; tarifa cero rechazada; piso inexistente rechazado; errores antes de persistir; CRUD; duplicados; roles; CSRF; logout y registros anteriores legibles.
- PostgreSQL real: CRUD de pisos y habitaciones, relación FK, capacidad cero rechazada con HTTP 400 sin guardar, protección de eliminación de piso relacionado, persistencia después de reiniciar el backend y habitación 101 conservada. Resultado PASS del lanzador actualizado.
- Prueba DOM conectada a PostgreSQL: creación de piso desde el formulario, aparición en el dropdown, creación y edición de habitación y visualización del nombre del piso. Resultado PASS. Se retiraron solo los registros temporales de esas pruebas.
- La habitación 101 anterior sigue registrada. Capacidad, piso y estado operativo permanecen sin configurar hasta que el administrador indique sus datos reales.
- render.yaml validado contra el esquema oficial https://render.com/schema/render.yaml.json.
- No se comprobó la construcción de Docker ni se publicó en Render. El usuario pidió dejar el despliegue preparado.
- No se realizó una revisión manual completa del navegador ni se grabó el video.
- Se creó un respaldo PostgreSQL local en work fuera del repositorio. No se publica.
- No se implementó el algoritmo de asignación ni reservas. Esta entrega contiene la administración que alimentará ese core.

## Bloqueos por fechas — 19 de noviembre de 2026

- Compilación del JAR: correcta.
- Suite HTTP/JPA: 10 pruebas, sin fallos ni errores, con H2 temporal en modo PostgreSQL.
- Validación de fechas, motivo, referencia a habitación y cruces inclusivos. Se admite un bloqueo de un solo día.
- CRUD, reasignación de habitación, rechazo de edición superpuesta y protección al eliminar habitaciones relacionadas.
- Dos peticiones simultáneas para una habitación: una devuelve 201 y la otra 409.
- Consulta de periodos: excluye habitaciones con bloqueos coincidentes y admite habitaciones sin cruces.
- Autenticación, rol ADMIN y CSRF cubren también los nuevos endpoints.
- Prueba del DOM con jsdom y HTTP real contra servidor local con H2: selector de habitaciones, rechazo de fechas sin persistencia, creación, edición y consulta correctos.
- No se ha probado esta ampliación contra PostgreSQL de Render todavía. La consulta comprueba bloqueos, no confirma reservas ni calcula asignaciones de grupos.
## Varios hoteles — 26 de noviembre de 2026

- Verificación final: 10 pruebas HTTP/JPA aprobadas, sin fallos ni errores, con H2 temporal en modo PostgreSQL. JAR compilado correctamente.
- CRUD de hoteles, pisos y habitaciones; listados filtrados por hotel; validación de capacidad, tarifa, referencias y relación hotel/piso.
- Habitación 101 y nombre de piso repetibles en hoteles distintos; duplicados dentro del mismo hotel rechazados. Prueba de dos solicitudes simultáneas: una creación y un conflicto.
- Protección contra eliminar hoteles o pisos con datos relacionados, contra traslados accidentales entre hoteles y contra acceso sin ADMIN o sin CSRF.
- Migración desde un esquema anterior con unicidad global: asignación a Hotel principal, conservación de habitación 101 y sus valores, habitación sin piso/capacidad preservada, reemplazo de restricciones y ejecución repetida sin duplicar hoteles.
- Bloqueos retirados de la interfaz y la API. La tabla histórica y su FK se conservan; se verifica que su historial no se borre.
- DOM con jsdom conectado a servidor HTTP real: creación de dos hoteles, selección dependiente de pisos, habitación 101 en cada hotel, rechazo de duplicados, edición aislada, indicadores y descarte de respuestas tardías al cambiar de hotel. Fixtures eliminados al terminar.
- Sintaxis del lanzador PowerShell comprobada. El modo Verify se actualizó para catálogos por hotel y datos temporales.
- No se ejecutó el modo Verify contra PostgreSQL local: Docker no estaba en ejecución. La migración en PostgreSQL público requiere comprobar el despliegue de esta versión.

Los apartados anteriores describen versiones históricas; la función de bloqueos ya no está activa en esta versión.
