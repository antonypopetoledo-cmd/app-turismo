# VaoTrip

Aplicación web de turismo para explorar destinos y ofrecer tours. Actualmente se está diferenciando el menú desplegable de usuarios autenticados según su rol, usando Spring Security y Thymeleaf.

- **Turista:** Favoritos, Mis tours, Mensajes, Perfil y Cerrar sesión.
- **Proveedor:** Gestionar tours, Reservas, Mensajes, Perfil y Cerrar sesión.
- Las opciones del proveedor son visuales por ahora; sus rutas y funcionalidades aún no están implementadas.

El menú reutiliza el fragmento `src/main/resources/templates/fragments/navbar.html`. Se conserva el menú actual para administradores y el comportamiento para usuarios no autenticados.
