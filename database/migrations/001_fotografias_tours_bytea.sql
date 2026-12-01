BEGIN;

ALTER TABLE public.tours_images
    ADD COLUMN IF NOT EXISTS image_data BYTEA,
    ADD COLUMN IF NOT EXISTS content_type VARCHAR(50),
    ALTER COLUMN url DROP NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'public.tours_images'::regclass
          AND conname = 'ck_tours_images_origen'
    ) THEN
        ALTER TABLE public.tours_images ADD CONSTRAINT ck_tours_images_origen CHECK (
            (url IS NOT NULL AND image_data IS NULL AND content_type IS NULL)
            OR
            (url IS NULL AND image_data IS NOT NULL AND content_type IS NOT NULL
                AND octet_length(image_data) BETWEEN 1 AND 2097152
                AND content_type IN ('image/jpeg', 'image/png'))
        );
    END IF;
END $$;

COMMIT;
