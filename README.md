# VaoTrip

Aplicación web de turismo para explorar destinos y ofrecer tours. Actualmente se está diferenciando el menú desplegable de usuarios autenticados según su rol, usando Spring Security y Thymeleaf.

- **Turista:** Favoritos, Mis tours, Mensajes, Perfil y Cerrar sesión.
- **Proveedor:** Gestionar tours, Reservas, Mensajes, Perfil y Cerrar sesión.
- **Gestionar tours** permite crear, publicar y consultar los tours propios. Reservas, mensajes y perfil no forman parte de este flujo.

El menú reutiliza el fragmento `src/main/resources/templates/fragments/navbar.html`. Se conserva el menú actual para administradores y el comportamiento para usuarios no autenticados.

## Publicar un tour

Entra como proveedor y ve a **Gestionar tours → Crear tour**. En **Itinerario**, escribe una dirección pública y pulsa **Verificar dirección**. Si hay varias coincidencias, elige la correcta. Si el tour termina en el punto de encuentro, el servidor reutiliza ese resultado. Las referencias duran hasta 30 minutos y se pierden si se reinicia la aplicación; en ese caso, verifica de nuevo la dirección señalada sin rellenar el resto del formulario.

Al pulsar **Publicar tour**, el servidor guarda todo en una sola transacción y deja el tour aprobado y visible. El tour aparece en **Gestionar tours** y en el catálogo público. Se genera una salida por fecha que coincida con los días seleccionados, en un rango de hasta 366 días inclusive, desde hoy o una fecha futura. El precio en USD es por persona y se aplica tanto al tour como a sus salidas.

Por defecto, Spring Boot consulta el servicio público de Nominatim. Revisa su [política de uso](https://operations.osmfoundation.org/policies/nominatim/): úsalo solo para consultas manuales y con tráfico moderado, sin autocompletado, búsquedas masivas, datos personales ni información confidencial. El servidor envía un `User-Agent` propio, mantiene una caché en memoria y limita las consultas externas a una por segundo **por instancia**. Usa una sola instancia con el servicio público; para varios servidores, centraliza la caché y el límite en un único proxy o usa otra instancia de Nominatim. Puedes cambiar el servicio con `NOMINATIM_URL` (URL base) y personalizar la identificación y el contacto de la aplicación con `NOMINATIM_USER_AGENT`, sin cambiar el código.

## Migraciones de PostgreSQL

1. Detén la aplicación y haz un respaldo de tu base de datos. Usa una cuenta que pueda alterar las tablas. Si `psql` no está en el `PATH` de Windows, usa la ruta completa a `psql.exe` en la carpeta `bin` de PostgreSQL.
2. Si partes de una base vacía, primero inicia la aplicación para que Hibernate cree las tablas y luego detenla. Estos scripts modifican tablas existentes; no crean el esquema inicial.
3. Desde la raíz del proyecto, ejecuta los scripts en orden. Ajusta el host, usuario y nombre de la base si tu entorno usa otros valores. `psql` solicitará tu contraseña si es necesario.

```powershell
psql -h localhost -U postgres -d vaotrip -v ON_ERROR_STOP=1 `
  -f database/migrations/001_fotografias_tours_bytea.sql `
  -f database/migrations/002_simplificar_tour_stops.sql `
  -f database/migrations/003_precision_coordenadas_tours.sql
```

- **001:** habilita fotos en `BYTEA` y conserva las fotos que usan URL.
- **002:** permite `NULL` en `tour_stops.place_id` y `tour_stops.duration`. No elimina la clave foránea ni afecta las paradas existentes.
- **003:** amplía a 18 decimales las cuatro coordenadas de `tours`. Conserva los valores existentes; no recupera la precisión que se haya perdido al guardar datos antiguos.

Los scripts se pueden volver a ejecutar. Si uno falla, corrige el error antes de iniciar la aplicación: `ON_ERROR_STOP` impide que se ejecuten los scripts posteriores. Para verificar el resultado:

```powershell
psql -h localhost -U postgres -d vaotrip -c '\d public.tours_images' -c '\d public.tour_stops' -c '\d public.tours'
```

Comprueba que `image_data` es `bytea`, que `place_id` y `duration` ya no tienen `not null` y que las coordenadas son `numeric(38,18)`. Después, vuelve a iniciar la aplicación.

## Fotografías y pruebas

Se admiten hasta 5 fotos JPG o PNG de 2 MB (2 097 152 bytes) cada una, con un máximo de 6000 píxeles por lado y 24 megapíxeles. Las fotos binarias se sirven en `/tours/fotos/{id}`; las URL existentes se usan directamente.

Ejecuta `./mvnw.cmd test` en PowerShell con PostgreSQL disponible y las migraciones aplicadas en una base de desarrollo o de pruebas. Las pruebas de integración del proyecto usan datos de ejemplo existentes; para usar otra base sin cambiar el repositorio, configura `SPRING_DATASOURCE_URL` para esa ejecución.
