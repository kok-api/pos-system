ALTER TABLE categories ADD COLUMN IF NOT EXISTS category_name_kh VARCHAR(100);
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS supplier_name_kh VARCHAR(200);
ALTER TABLE products ADD COLUMN IF NOT EXISTS product_name_kh VARCHAR(200);

UPDATE categories SET category_name_kh = category_name WHERE category_name_kh IS NULL;
UPDATE suppliers SET supplier_name_kh = supplier_name WHERE supplier_name_kh IS NULL;
UPDATE products SET product_name_kh = product_name WHERE product_name_kh IS NULL;

ALTER TABLE categories ALTER COLUMN category_name_kh SET NOT NULL;
ALTER TABLE suppliers ALTER COLUMN supplier_name_kh SET NOT NULL;
ALTER TABLE products ALTER COLUMN product_name_kh SET NOT NULL;
