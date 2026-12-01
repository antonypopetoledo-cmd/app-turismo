BEGIN;

ALTER TABLE public.tours
    ALTER COLUMN meeting_point_latitud TYPE NUMERIC(38, 18),
    ALTER COLUMN meeting_point_longitud TYPE NUMERIC(38, 18),
    ALTER COLUMN finish_point_latitud TYPE NUMERIC(38, 18),
    ALTER COLUMN finish_point_longitud TYPE NUMERIC(38, 18);

COMMIT;
