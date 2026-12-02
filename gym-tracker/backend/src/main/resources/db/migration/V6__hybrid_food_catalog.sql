ALTER TABLE food_items ADD COLUMN description TEXT;
ALTER TABLE food_items ADD COLUMN brand VARCHAR(255);
ALTER TABLE food_items ADD COLUMN barcode VARCHAR(64);
ALTER TABLE food_items ADD COLUMN reference_unit VARCHAR(30) NOT NULL DEFAULT 'g';
ALTER TABLE food_items ADD COLUMN nutrition_basis VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN';
ALTER TABLE food_items ADD COLUMN source_type VARCHAR(30) NOT NULL DEFAULT 'INTERNAL';
ALTER TABLE food_items ADD COLUMN external_provider VARCHAR(80);
ALTER TABLE food_items ADD COLUMN external_id VARCHAR(255);
ALTER TABLE food_items ADD COLUMN external_source_url VARCHAR(1000);
ALTER TABLE food_items ADD COLUMN owner_user_id BIGINT REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE food_items ADD COLUMN imported_at TIMESTAMP;
ALTER TABLE food_items ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE food_items ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

UPDATE food_items SET reference_unit = 'g' WHERE reference_unit IS NULL;
UPDATE food_items SET nutrition_basis = 'UNKNOWN' WHERE nutrition_basis IS NULL;
UPDATE food_items SET source_type = 'INTERNAL' WHERE source_type IS NULL;
UPDATE food_items SET updated_at = created_at WHERE updated_at IS NULL;
UPDATE food_items SET version = 0 WHERE version IS NULL;
UPDATE food_items SET barcode = NULL WHERE barcode = '';

ALTER TABLE food_items ADD CONSTRAINT chk_food_items_reference_unit
    CHECK (reference_unit IN ('g', 'ml'));
ALTER TABLE food_items ADD CONSTRAINT chk_food_items_nutrition_basis
    CHECK (nutrition_basis IN ('PER_100_G', 'PER_100_ML', 'PER_SERVING', 'UNKNOWN'));
ALTER TABLE food_items ADD CONSTRAINT chk_food_items_source_type
    CHECK (source_type IN ('INTERNAL', 'EXTERNAL_IMPORTED', 'CUSTOM'));
ALTER TABLE food_items ADD CONSTRAINT chk_food_items_custom_owner
    CHECK (
        (source_type = 'CUSTOM' AND owner_user_id IS NOT NULL) OR
        (source_type <> 'CUSTOM' AND owner_user_id IS NULL)
    );
ALTER TABLE food_items ADD CONSTRAINT chk_food_items_external_provenance
    CHECK (
        source_type <> 'EXTERNAL_IMPORTED' OR
        (external_provider IS NOT NULL AND external_id IS NOT NULL)
    );

CREATE INDEX idx_food_items_category ON food_items(category);
CREATE INDEX idx_food_items_brand ON food_items(brand);
CREATE INDEX idx_food_items_name ON food_items(name);
CREATE INDEX idx_food_items_source_type ON food_items(source_type);
CREATE INDEX idx_food_items_owner ON food_items(owner_user_id);
CREATE INDEX idx_food_items_external_provider ON food_items(external_provider, external_id);
CREATE UNIQUE INDEX uq_food_items_barcode ON food_items(barcode);
CREATE UNIQUE INDEX uq_food_items_external ON food_items(external_provider, external_id);

CREATE INDEX idx_food_items_custom_owner_name ON food_items(owner_user_id, name);
