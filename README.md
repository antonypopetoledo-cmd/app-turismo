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
5. En tu `src/main/resources/application.properties` local, cambia cualquier `spring.jpa.hibernate.ddl-auto=update` por `spring.jpa.hibernate.ddl-auto=validate` antes de arrancar. Revisa también que `SPRING_JPA_HIBERNATE_DDL_AUTO` no lo sobrescriba. Conserva tu conexión y credenciales, sin publicarlas. Con `validate`, Hibernate no altera el esquema; un arranque exitoso no comprueba por sí solo la nulabilidad ni el `CHECK` de las fotos.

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

Confirma que no aparece `order`; que `url`, `image_data`, `content_type`, `place_id` y `duration` admiten `NULL`; que `image_data` es `bytea`; que `creation_date` es `date NOT NULL`; que la precisión y escala de coordenadas son `38` y `18`; y que el `CHECK` de fotos y la FK de `place_id` están validados.

### Diagnóstico y reparación de `tours_images`

En pgAdmin, comprueba que la conexión corresponde al mismo servidor, puerto, base y esquema de VaoTrip:

```sql
SELECT inet_server_addr(), inet_server_port(), current_database(), current_schema(),
       current_setting('search_path') AS search_path, to_regclass('tours_images') AS tabla_efectiva;

SELECT attname AS columna, format_type(atttypid, atttypmod) AS tipo,
       NOT attnotnull AS admite_null
FROM pg_attribute
WHERE attrelid = to_regclass('public.tours_images') AND NOT attisdropped
  AND attname IN ('url', 'image_data', 'content_type', 'display_order', 'order')
ORDER BY attname;

SELECT conname, convalidated, pg_get_constraintdef(oid) AS definicion
FROM pg_constraint WHERE conrelid = to_regclass('public.tours_images')
ORDER BY conname;
```

Resultado esperado: `url varchar(500)`, `image_data bytea` y `content_type varchar(50)` admiten `NULL`; existe `display_order integer NOT NULL` y no existe `order`. El `CHECK` validado `ck_tours_images_origen` exige **o bien** URL sin binario ni MIME, **o bien** binario (de 1 a 2 097 152 bytes) con MIME `image/jpeg` o `image/png` y sin URL.

- **Si todo coincide**, no vuelvas a migrar por este cambio.
- **Si lo único incorrecto es `url NOT NULL`** y el resto del catálogo ya fue migrado, detén VaoTrip, haz el respaldo y ejecuta exactamente esto en la base correcta. Luego repite las consultas anteriores:

  ```sql
  BEGIN;
  SET LOCAL lock_timeout = '5s';
  ALTER TABLE public.tours_images ALTER COLUMN url DROP NOT NULL;
  COMMIT;
  ```

- **Si faltan columnas o el `CHECK`, o sigue existiendo `order`**, aplica el [SQL consolidado](database/actualizar_bd_vaotrip.sql) completo según los pasos de arriba. Si detecta un tipo o restricción incompatible y revierte, revisa el diagnóstico en una copia; no conviertas tipos ni elimines restricciones a ciegas.

`PreparedStatementCallback` es un mensaje envolvente de Spring JDBC. Busca el último `Caused by` y el SQLSTATE de PostgreSQL: `23502` en `url` indica que aún hay un `NOT NULL`; `23514` señala un `CHECK`; `42703`, una columna faltante. Una migración que se ejecutó en otra base/esquema o terminó en `ROLLBACK` no corrige la tabla efectiva. **Clean and Build no migra tu base habitual.**

## Clean and Build para los tres integrantes

Se admiten hasta 5 fotos JPG o PNG de 2 MB (2 097 152 bytes) cada una, con un máximo de 6000 píxeles por lado y 24 megapíxeles. Las fotos binarias se sirven en `/tours/fotos/{id}`; las URL existentes se usan directamente.

Las 46 pruebas se ejecutan por defecto. Usa Java 17 y tu PostgreSQL local, sin Docker ni registros preparados a mano. Las pruebas de compra usan PostgreSQL real para verificar transacciones y concurrencia.

1. Descarga los cambios de `feature/catalogo`. En pgAdmin crea **una vez** la base vacía `vaotrip_pruebas`, separada de la habitual. Selecciona como propietario tu usuario existente de PostgreSQL, o pide al administrador que te dé permiso para conectar y crear esquemas ahí. No cambies contraseñas. No copies registros ni apliques migraciones en esa base para ejecutar las pruebas.
2. En PowerShell, desde la raíz del proyecto, configura la conexión de pruebas y ejecuta dos builds consecutivos (el segundo solo si el primero termina bien):

   ```powershell
   $env:VAOTRIP_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/vaotrip_pruebas'
   $cred = Get-Credential -Message 'Usuario existente de PostgreSQL para vaotrip_pruebas'
   $env:VAOTRIP_TEST_DB_USER = $cred.UserName
   $env:VAOTRIP_TEST_DB_PASSWORD = $cred.GetNetworkCredential().Password

   .\mvnw.cmd clean verify
   if ($LASTEXITCODE -eq 0) { .\mvnw.cmd clean verify }
   ```

   Ajusta servidor/puerto si son distintos y conserva `/vaotrip_pruebas` sin parámetros. Si usas **Clean and Build** desde el IDE, ábrelo desde un proceso que herede esas tres variables o configúralas en el entorno de ejecución de Maven. Para correr solo las pruebas: `.\mvnw.cmd test`.
3. Para **arrancar VaoTrip**, usa tu configuración habitual con `ddl-auto=validate`. Verifica `tours_images` en **tu base habitual** con las consultas de arriba y corrige solo si hace falta. Con cero proveedores puedes registrar el primero desde `/registro`; no necesitas dar de alta a un segundo para publicar, editar o recibir reservas.

La suite comprueba el nombre de la base conectada, crea un esquema nuevo `pruebas_*`, genera usuarios, ubicaciones, tours y reservas según cada caso, y elimina su esquema al terminar normalmente. Solo los casos de aislamiento crean otro proveedor. Si falta configuración o falla la conexión, el build falla sin recurrir a `SPRING_DATASOURCE_*` ni a `application.properties`. Los informes quedan en `target/surefire-reports`.
