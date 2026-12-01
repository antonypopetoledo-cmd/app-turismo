-- VaoTrip: ejecutar el archivo completo en Query Tool de pgAdmin 4.
-- Requiere el esquema del catálogo en public. No crea tablas de la aplicación.
BEGIN;
SET LOCAL search_path = pg_catalog, pg_temp;
SET LOCAL lock_timeout = '5s';
SET LOCAL row_security = off;

DO $migracion$
DECLARE
    -- Opcional: fechas de una fuente histórica verificada, por ID local de usuario.
    -- Ejemplo de formato: '{"42":"2024-05-17"}'::jsonb. No compartir datos reales en Git.
    fechas_historicas CONSTANT jsonb := '{}'::jsonb;
    -- Cambiar a true en una copia local SOLO con aprobación explícita del equipo.
    aceptar_fecha_de_sustitucion CONSTANT boolean := false;

    tablas CONSTANT text[] := ARRAY[
        'bookings', 'locations', 'messages', 'places', 'suppliers',
        'tour_stop_activities', 'tour_stops', 'tourists', 'tours', 'tours_departures',
        'tours_exclusions', 'tours_images', 'tours_inclusions', 'tours_recommendations',
        'tours_restrictions', 'users'
    ];
    coordenadas CONSTANT text[] := ARRAY[
        'meeting_point_latitud', 'meeting_point_longitud',
        'finish_point_latitud', 'finish_point_longitud'
    ];
    nombre_check CONSTANT text := 'ck_tours_images_origen';
    regla_fotos CONSTANT text := $regla$
        (url IS NOT NULL AND image_data IS NULL AND content_type IS NULL)
        OR (url IS NULL AND image_data IS NOT NULL AND content_type IS NOT NULL
            AND octet_length(image_data) BETWEEN 1 AND 2097152
            AND content_type IN ('image/jpeg', 'image/png'))
    $regla$;
    tabla text;
    columna text;
    columna_orden text;
    faltantes text[] := ARRAY[]::text[];
    cambios_coordenadas text[] := ARRAY[]::text[];
    chequeo record;
    atributo record;
    restriccion record;
    definicion_esperada text;
    definicion_restaurada text;
    definicion_existente text;
    datos_incompatibles boolean;
    existe_orden boolean;
    existe_orden_nuevo boolean;
    fechas_pendientes bigint;
BEGIN
    FOREACH tabla IN ARRAY tablas LOOP
        IF NOT EXISTS (
            SELECT FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE n.nspname = 'public' AND c.relname = tabla AND c.relkind = 'r'
              AND NOT EXISTS (SELECT FROM pg_inherits i WHERE c.oid IN (i.inhrelid, i.inhparent))
        ) THEN
            faltantes := array_append(faltantes, tabla);
        END IF;
    END LOOP;
    IF cardinality(faltantes) > 0 THEN
        RAISE EXCEPTION 'No existe un esquema completo del catálogo en public. Tablas faltantes o no compatibles: %.',
            array_to_string(faltantes, ', ')
            USING HINT = 'Consulta el paso previo del README. No se crearon tablas ni se cambiaron registros.';
    END IF;

    -- Impide cambios concurrentes entre las comprobaciones y el DDL.
    FOREACH tabla IN ARRAY tablas LOOP
        EXECUTE format('LOCK TABLE public.%I IN %s MODE', tabla,
            CASE WHEN tabla IN ('tour_stops', 'tours', 'tours_images', 'users')
                THEN 'ACCESS EXCLUSIVE' ELSE 'ACCESS SHARE' END);
    END LOOP;

    FOR chequeo IN SELECT * FROM (VALUES
        ('bookings', 'tour_departure_id', 'tours_departures'),
        ('bookings', 'tourist_id', 'tourists'),
        ('messages', 'booking_id', 'bookings'),
        ('messages', 'user_id', 'users'),
        ('places', 'location_id', 'locations'),
        ('suppliers', 'user_id', 'users'),
        ('tour_stop_activities', 'tour_stop_id', 'tour_stops'),
        ('tour_stops', 'place_id', 'places'),
        ('tour_stops', 'tour_id', 'tours'),
        ('tourists', 'user_id', 'users'),
        ('tours', 'location_id', 'locations'),
        ('tours', 'supplier_id', 'suppliers'),
        ('tours_departures', 'tour_id', 'tours'),
        ('tours_exclusions', 'tour_id', 'tours'),
        ('tours_images', 'tour_id', 'tours'),
        ('tours_inclusions', 'tour_id', 'tours'),
        ('tours_recommendations', 'tour_id', 'tours'),
        ('tours_restrictions', 'tour_id', 'tours')
    ) AS relaciones(origen, campo, destino) LOOP
        IF NOT EXISTS (
            SELECT FROM pg_constraint c
            JOIN pg_attribute a ON a.attrelid = c.conrelid AND ARRAY[a.attnum] = c.conkey
            JOIN pg_attribute d ON d.attrelid = c.confrelid AND ARRAY[d.attnum] = c.confkey
            WHERE c.conrelid = format('public.%I', chequeo.origen)::regclass
              AND c.confrelid = format('public.%I', chequeo.destino)::regclass
              AND a.attname = chequeo.campo AND d.attname = 'id'
              AND c.contype = 'f' AND c.convalidated
              AND coalesce((to_jsonb(c)->>'conenforced')::boolean, true)
        ) THEN
            RAISE EXCEPTION 'Falta una FK validada de %.% a %(id).',
                chequeo.origen, chequeo.campo, chequeo.destino;
        END IF;
    END LOOP;

    FOR chequeo IN SELECT * FROM (VALUES
        ('users', 'id', 'bigint', true),
        ('users', 'creation_date', 'date', false),
        ('tours_images', 'url', 'character varying(500)', true),
        ('tours_images', 'image_data', 'bytea', false),
        ('tours_images', 'content_type', 'character varying(50)', false),
        ('tour_stops', 'duration', 'character varying(255)', true),
        ('tour_stops', 'place_id', 'bigint', true)
    ) AS columnas(relacion, campo, tipo, requerida) LOOP
        SELECT format_type(atttypid, atttypmod) AS tipo, attgenerated, attidentity INTO atributo
        FROM pg_attribute WHERE attrelid = format('public.%I', chequeo.relacion)::regclass
          AND attname = chequeo.campo AND NOT attisdropped;
        IF NOT FOUND THEN
            IF chequeo.requerida THEN
                RAISE EXCEPTION 'Falta la columna %.%.', chequeo.relacion, chequeo.campo;
            END IF;
        ELSIF atributo.tipo <> chequeo.tipo OR atributo.attgenerated <> ''
              OR (chequeo.campo <> 'id' AND atributo.attidentity <> '') THEN
            RAISE EXCEPTION 'Columna incompatible: %.%. Se esperaba %.',
                chequeo.relacion, chequeo.campo, chequeo.tipo;
        END IF;
    END LOOP;

    FOREACH tabla IN ARRAY ARRAY['tours_images', 'tour_stops'] LOOP
        SELECT coalesce(bool_or(attname = 'order'), false), coalesce(bool_or(attname = 'display_order'), false)
        INTO existe_orden, existe_orden_nuevo FROM pg_attribute
        WHERE attrelid = format('public.%I', tabla)::regclass AND NOT attisdropped;
        IF existe_orden = existe_orden_nuevo THEN
            RAISE EXCEPTION 'La tabla % debe tener exactamente una columna entre "order" y display_order.', tabla
                USING HINT = 'Si existen las dos, compara los valores por ID antes de decidir cómo reconciliarlas.';
        END IF;
        columna_orden := CASE WHEN existe_orden THEN 'order' ELSE 'display_order' END;
        IF NOT EXISTS (
            SELECT FROM pg_attribute WHERE attrelid = format('public.%I', tabla)::regclass
              AND attname = columna_orden AND NOT attisdropped AND atttypid = 'integer'::regtype
              AND attnotnull AND attgenerated = '' AND attidentity = ''
        ) THEN
            RAISE EXCEPTION 'Columna incompatible: %.%. Se esperaba integer NOT NULL.', tabla, columna_orden;
        END IF;
        IF existe_orden THEN
            EXECUTE format('ALTER TABLE public.%I RENAME COLUMN %I TO display_order', tabla, columna_orden);
        END IF;
    END LOOP;

    FOREACH columna IN ARRAY coordenadas LOOP
        SELECT atttypid, format_type(atttypid, atttypmod) AS tipo, attnotnull, attgenerated
        INTO atributo FROM pg_attribute WHERE attrelid = 'public.tours'::regclass
          AND attname = columna AND NOT attisdropped;
        IF NOT FOUND OR atributo.atttypid <> 'numeric'::regtype OR NOT atributo.attnotnull
           OR atributo.attgenerated <> '' THEN
            RAISE EXCEPTION 'Coordenada incompatible: tours.%. Se esperaba numeric NOT NULL.', columna;
        END IF;
        IF atributo.tipo <> 'numeric(38,18)' THEN
            EXECUTE format(
                'SELECT EXISTS (SELECT FROM public.tours WHERE %1$I <> round(%1$I, 18) OR abs(round(%1$I, 18)) >= 1e20)',
                columna) INTO datos_incompatibles;
            IF datos_incompatibles THEN
                RAISE EXCEPTION 'No se puede convertir tours.% a numeric(38,18) sin perder valores o precisión.', columna;
            END IF;
            cambios_coordenadas := array_append(cambios_coordenadas,
                format('ALTER COLUMN %I TYPE numeric(38,18)', columna));
        END IF;
    END LOOP;
    IF cardinality(cambios_coordenadas) > 0 THEN
        EXECUTE 'ALTER TABLE public.tours ' || array_to_string(cambios_coordenadas, ', ');
    END IF;

    IF NOT EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.users'::regclass
                   AND attname = 'creation_date' AND NOT attisdropped) THEN
        ALTER TABLE public.users ADD COLUMN creation_date date;
    END IF;
    IF EXISTS (SELECT FROM public.users WHERE creation_date IS NULL) THEN
        IF EXISTS (SELECT FROM pg_trigger WHERE tgrelid = 'public.users'::regclass AND NOT tgisinternal
                   AND tgenabled <> 'D' AND (tgtype::integer & 16) <> 0)
           OR EXISTS (SELECT FROM pg_rewrite WHERE ev_class = 'public.users'::regclass AND ev_type = '2'
                      AND ev_enabled <> 'D') THEN
            RAISE EXCEPTION 'users tiene triggers o reglas de UPDATE personalizados. Revisa sus efectos antes de rellenar fechas.';
        END IF;
        IF jsonb_typeof(fechas_historicas) IS DISTINCT FROM 'object' THEN
            RAISE EXCEPTION 'fechas_historicas debe ser un objeto JSON con IDs y fechas ISO.';
        END IF;
        IF EXISTS (SELECT FROM jsonb_each(fechas_historicas) f
                   WHERE f.key !~ '^[1-9][0-9]*$' OR jsonb_typeof(f.value) <> 'string'
                      OR (f.value #>> '{}') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$') THEN
            RAISE EXCEPTION 'fechas_historicas contiene un ID o fecha que no sigue el formato esperado.';
        END IF;
        IF EXISTS (SELECT FROM jsonb_object_keys(fechas_historicas) f(id)
                   WHERE NOT EXISTS (SELECT FROM public.users u WHERE u.id = f.id::bigint)) THEN
            RAISE EXCEPTION 'fechas_historicas contiene un ID que no existe en esta base.';
        END IF;
        UPDATE public.users u SET creation_date = f.fecha::date
            FROM jsonb_each_text(fechas_historicas) f(id, fecha)
            WHERE u.id = f.id::bigint AND u.creation_date IS NULL;
        SELECT count(*) INTO fechas_pendientes FROM public.users WHERE creation_date IS NULL;
        IF fechas_pendientes > 0 THEN
            IF NOT aceptar_fecha_de_sustitucion THEN
                RAISE EXCEPTION 'Falta una fecha histórica para % usuario(s). No se aplicó ninguna actualización.', fechas_pendientes
                    USING HINT = 'Completa fechas_historicas con una fuente fiable o solicita aprobación del equipo antes de habilitar CURRENT_DATE.';
            END IF;
            UPDATE public.users SET creation_date = CURRENT_DATE WHERE creation_date IS NULL;
            RAISE NOTICE 'Se asignó CURRENT_DATE como fecha de sustitución a % usuario(s).', fechas_pendientes;
        END IF;
    END IF;
    IF EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.users'::regclass
               AND attname = 'creation_date' AND NOT attnotnull AND NOT attisdropped) THEN
        ALTER TABLE public.users ALTER COLUMN creation_date SET NOT NULL;
    END IF;

    IF NOT EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.tours_images'::regclass
                   AND attname = 'image_data' AND NOT attisdropped) THEN
        ALTER TABLE public.tours_images ADD COLUMN image_data bytea;
    END IF;
    IF NOT EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.tours_images'::regclass
                   AND attname = 'content_type' AND NOT attisdropped) THEN
        ALTER TABLE public.tours_images ADD COLUMN content_type varchar(50);
    END IF;
    -- Un CHECK adicional sobre estos campos podría seguir rechazando los NULL.
    SELECT c.conname, c.conrelid::regclass AS relacion INTO restriccion
    FROM pg_constraint c JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = ANY(c.conkey)
    WHERE c.contype = 'c' AND (
        (c.conrelid = 'public.tours_images'::regclass AND c.conname <> nombre_check
         AND a.attname IN ('url', 'image_data', 'content_type'))
        OR (c.conrelid = 'public.tour_stops'::regclass AND a.attname IN ('place_id', 'duration'))
    ) LIMIT 1;
    IF FOUND THEN
        RAISE EXCEPTION 'CHECK adicional no previsto en %: %. No se modificó la restricción.',
            restriccion.relacion, restriccion.conname;
    END IF;

    IF EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.tour_stops'::regclass
               AND attname IN ('place_id', 'duration') AND attnotnull AND NOT attisdropped) THEN
        ALTER TABLE public.tour_stops ALTER COLUMN place_id DROP NOT NULL,
                                     ALTER COLUMN duration DROP NOT NULL;
    END IF;
    IF EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.tours_images'::regclass
               AND attname = 'url' AND attnotnull AND NOT attisdropped) THEN
        ALTER TABLE public.tours_images ALTER COLUMN url DROP NOT NULL;
    END IF;
    IF EXISTS (SELECT FROM pg_attribute WHERE attrelid = 'public.tours_images'::regclass
               AND attname IN ('image_data', 'content_type') AND attnotnull AND NOT attisdropped) THEN
        RAISE EXCEPTION 'image_data y content_type deben admitir NULL para conservar las fotos por URL.';
    END IF;

    SELECT c.oid, c.contype, c.convalidated, coalesce((to_jsonb(c)->>'conenforced')::boolean, true) AS activa
    INTO restriccion FROM pg_constraint c
    WHERE c.conrelid = 'public.tours_images'::regclass AND c.conname = nombre_check;
    IF NOT FOUND THEN
        EXECUTE format('ALTER TABLE public.tours_images ADD CONSTRAINT %I CHECK (%s)', nombre_check, regla_fotos);
    ELSE
        -- Compara el SQL normalizado por la misma versión de PostgreSQL, no solo el nombre.
        EXECUTE format('CREATE TEMP TABLE vaotrip_check_fotos (url varchar(500), image_data bytea,
            content_type varchar(50), CHECK (%s)) ON COMMIT DROP', regla_fotos);
        SELECT pg_get_expr(conbin, conrelid) INTO definicion_esperada FROM pg_constraint
        WHERE conrelid = 'pg_temp.vaotrip_check_fotos'::regclass AND contype = 'c';
        -- pg_dump restaura el SQL deparseado, que puede distribuir de otra forma los casts del enum de MIME.
        EXECUTE format('ALTER TABLE pg_temp.vaotrip_check_fotos ADD CONSTRAINT vaotrip_check_restaurado CHECK (%s)',
            definicion_esperada);
        SELECT pg_get_expr(conbin, conrelid) INTO definicion_restaurada FROM pg_constraint
        WHERE conrelid = 'pg_temp.vaotrip_check_fotos'::regclass AND conname = 'vaotrip_check_restaurado';
        SELECT pg_get_expr(conbin, conrelid) INTO definicion_existente FROM pg_constraint WHERE oid = restriccion.oid;
        IF restriccion.contype <> 'c' OR NOT restriccion.activa OR (
            definicion_existente IS DISTINCT FROM definicion_esperada
            AND definicion_existente IS DISTINCT FROM definicion_restaurada
        ) THEN
            RAISE EXCEPTION 'La restricción % ya existe, pero no coincide con el CHECK esperado.', nombre_check;
        END IF;
        IF NOT restriccion.convalidated THEN
            EXECUTE format('ALTER TABLE public.tours_images VALIDATE CONSTRAINT %I', nombre_check);
        END IF;
    END IF;

    RAISE NOTICE 'VaoTrip: esquema verificado en %. Comprueba que esta ejecución termine en COMMIT.', current_database();
END;
$migracion$;

COMMIT;
