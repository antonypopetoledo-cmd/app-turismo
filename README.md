# VaoTrip

Aplicación web de turismo para explorar destinos y ofrecer tours. Actualmente se está diferenciando el menú desplegable de usuarios autenticados según su rol, usando Spring Security y Thymeleaf.

- **Turista:** Favoritos, Mis tours, Mensajes, Perfil y Cerrar sesión.
- **Proveedor:** Gestionar tours, Reservas, Mensajes, Perfil y Cerrar sesión.
- **Gestionar tours** permite crear, publicar, consultar y editar los tours propios. Reservas, mensajes y perfil no forman parte de este flujo.

El menú reutiliza el fragmento `src/main/resources/templates/fragments/navbar.html`. Se conserva el menú actual para administradores y el comportamiento para usuarios no autenticados.

## Publicar un tour

Entra como proveedor y ve a **Gestionar tours → Crear tour**. En **Itinerario**, escribe una dirección pública y pulsa **Verificar dirección**. Si hay varias coincidencias, elige la correcta. Si el tour termina en el punto de encuentro, el servidor reutiliza ese resultado. Las referencias duran hasta 30 minutos y se pierden si se reinicia la aplicación; en ese caso, verifica de nuevo la dirección señalada sin rellenar el resto del formulario.

Al pulsar **Publicar tour**, el servidor guarda todo en una sola transacción y deja el tour aprobado y visible. El tour aparece en **Gestionar tours** y en el catálogo público. Se genera una salida por fecha que coincida con los días seleccionados, en un rango de hasta 366 días inclusive, desde hoy o una fecha futura. El precio en USD es por persona y se aplica tanto al tour como a sus salidas.

## Editar un tour

En **Gestionar tours**, pulsa **Editar** en uno de tus tours. El formulario conserva las direcciones que no cambien y pide verificar solo las nuevas. Puedes cambiar las paradas, conservar o quitar fotos, agregar otras y reorganizar la galería y la portada. En **Disponibilidad y precio**, el precio por persona se actualiza solo en las salidas futuras sin reservas; las salidas pasadas y las que ya tienen reservas conservan su precio. Si el tour tiene salidas, pero ninguna puede recibir el nuevo importe, el campo se bloquea. No se modifican fechas, horarios, cupos ni reservas. La edición no requiere migraciones adicionales.

Por defecto, Spring Boot consulta el servicio público de Nominatim. Revisa su [política de uso](https://operations.osmfoundation.org/policies/nominatim/): úsalo solo para consultas manuales y con tráfico moderado, sin autocompletado, búsquedas masivas, datos personales ni información confidencial. El servidor envía un `User-Agent` propio, mantiene una caché en memoria y limita las consultas externas a una por segundo **por instancia**. Usa una sola instancia con el servicio público; para varios servidores, centraliza la caché y el límite en un único proxy o usa otra instancia de Nominatim. Puedes cambiar el servicio con `NOMINATIM_URL` (URL base) y personalizar la identificación y el contacto de la aplicación con `NOMINATIM_USER_AGENT`, sin cambiar el código.

## Actualizar PostgreSQL con pgAdmin 4

1. **Detén VaoTrip**. En pgAdmin, haz clic derecho en tu base → **Backup…** y guarda un respaldo en formato **Custom**, fuera del repositorio. Preferiblemente, restaura el respaldo en una base aparte y haz primero el ensayo allí.
2. Selecciona tu base de VaoTrip en pgAdmin y abre **Query Tool** con una cuenta propietaria de las tablas y con permiso para crear tablas temporales. En una pestaña nueva, con **Auto commit** habilitado, comprueba que `SELECT current_database();` devuelve la base que querías actualizar.
3. Abre o pega **todo** [`database/actualizar_bd_vaotrip.sql`](database/actualizar_bd_vaotrip.sql), desde `BEGIN` hasta `COMMIT`, y pulsa **F5 / Execute script** sin seleccionar solo un fragmento. No ejecutes los archivos `001`–`003` aparte: se conservan como historial.
4. En **Messages**, comprueba que no hubo errores, que aparece `VaoTrip: esquema verificado` y que la ejecución termina en `COMMIT`. Si hay un error, no arranques VaoTrip: en esa pestaña ejecuta `ROLLBACK;` o usa **Rollback**, revisa el mensaje y vuelve a ejecutar el archivo completo cuando hayas resuelto la causa. Si hay un error de bloqueo, cierra conexiones o detén procesos que estén utilizando las tablas antes de reintentar.
5. Vuelve a abrir VaoTrip con `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`. Cada integrante puede usar su `application.properties` local (a partir de [`application.properties.example`](src/main/resources/application.properties.example)) o configurar `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` sin publicar sus credenciales.

El SQL es repetible en esquemas compatibles y se confirma en una sola transacción. Renombra `order` sin copiar ni borrar los valores, conserva las FK y las fotos con URL, permite guardar paradas sin duración ni lugar y convierte las coordenadas a `numeric(38,18)` solo si no perderían valor ni precisión. No crea datos de ejemplo. Se detiene si encuentra columnas de orden duplicadas, restricciones incompatibles o tablas requeridas ausentes.

### Usuarios sin fecha histórica

El SQL conserva cualquier `users.creation_date` ya registrada. Si faltan fechas, el mensaje indica cuántas filas siguen pendientes. Usa una fuente fiable (por ejemplo, un respaldo o registro de altas verificable) y, en una **copia local no versionada** del SQL, completa `fechas_historicas` con las fechas confirmadas `por ID` de **esa** base, en formato `'{"42":"2024-05-17"}'::jsonb`. No deduzcas el alta a partir de un tour o una reserva. Si queda alguna fecha sin fuente fiable, **solicita aprobación explícita del equipo** antes de poner `aceptar_fecha_de_sustitucion` en `true` en la copia local. `CURRENT_DATE` solo rellenará los nulos restantes y representa el día de la migración, no el alta real. Sin fuente ni aprobación, el SQL revierte todo.

### Bases vacías o anteriores al catálogo

- **Vacía:** arranca una vez con `SPRING_JPA_HIBERNATE_DDL_AUTO=update` para crear el esquema en `public`; detén VaoTrip y ejecuta el SQL consolidado.
- **Con usuarios, pero anterior al catálogo:** en una copia, si falta `users.creation_date`, agrega primero una columna anulable (`ALTER TABLE public.users ADD COLUMN IF NOT EXISTS creation_date date;`). Completa solo las fechas nulas con una fuente histórica confirmada y aplica `ALTER TABLE public.users ALTER COLUMN creation_date SET NOT NULL;` dentro de la misma transacción. Usa `UPDATE public.users SET creation_date = CURRENT_DATE WHERE creation_date IS NULL;` solo con la aprobación descrita arriba y como sustitución de los casos que no tienen fecha fiable. Con la fecha preparada, arranca una vez con `update`, comprueba que se creó el esquema, detén VaoTrip y ejecuta el consolidado. No uses `create` ni `create-drop` en una base con datos. El arranque con Hibernate puede cargar datos de ejemplo mediante los inicializadores existentes; el SQL consolidado no lo hace.
- **Catálogo parcial o personalizado:** si faltan tablas o FK, o hay un `order` y un `display_order` en la misma tabla, no arranques Hibernate para intentar arreglarlo a ciegas. Diagnostica en una copia qué falta o qué valores corresponden; restaura o repara ese esquema antes de reintentar. El SQL no inventa relaciones ni elige entre columnas duplicadas.

### Comprobación opcional en pgAdmin

```sql
SELECT table_name, column_name, data_type, is_nullable, numeric_precision, numeric_scale
FROM information_schema.columns
WHERE table_schema = 'public' AND (
    (table_name = 'users' AND column_name = 'creation_date') OR
    (table_name = 'tour_stops' AND column_name IN ('order', 'display_order', 'place_id', 'duration')) OR
    (table_name = 'tours_images' AND column_name IN ('order', 'display_order', 'url', 'image_data', 'content_type')) OR
    (table_name = 'tours' AND column_name IN ('meeting_point_latitud', 'meeting_point_longitud',
                                             'finish_point_latitud', 'finish_point_longitud'))
)
ORDER BY table_name, column_name;

SELECT conrelid::regclass AS tabla, conname, convalidated, pg_get_constraintdef(oid) AS definicion
FROM pg_constraint
WHERE (conrelid = 'public.tour_stops'::regclass AND contype = 'f')
   OR (conrelid = 'public.tours_images'::regclass AND conname = 'ck_tours_images_origen');
```

Confirma que no aparece `order`; que `url`, `place_id` y `duration` admiten `NULL`; que `image_data` es `bytea`; que `creation_date` es `date NOT NULL`; que la precisión y escala de coordenadas son `38` y `18`; y que el `CHECK` de fotos y la FK de `place_id` están validados.

## Fotografías y pruebas

Se admiten hasta 5 fotos JPG o PNG de 2 MB (2 097 152 bytes) cada una, con un máximo de 6000 píxeles por lado y 24 megapíxeles. Las fotos binarias se sirven en `/tours/fotos/{id}`; las URL existentes se usan directamente.

Ejecuta `.\mvnw.cmd test` en PowerShell contra una **base de pruebas separada**, con el SQL consolidado ya aplicado. Configura su URL y credenciales con `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD`. Las pruebas de integración necesitan datos de prueba (al menos dos proveedores y un turista); no uses tu base habitual.
