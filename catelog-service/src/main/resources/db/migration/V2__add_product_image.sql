ALTER TABLE products
    ADD COLUMN IF NOT EXISTS file_media_id BIGINT REFERENCES file_media(id);
