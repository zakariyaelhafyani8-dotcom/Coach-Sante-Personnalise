-- V5: retain daily/weekly structure of generated nutrition plans

ALTER TABLE nutrition_plans
    ADD COLUMN plan_type VARCHAR(30) NOT NULL DEFAULT 'MANUAL';

ALTER TABLE nutrition_plans
    ADD COLUMN days_count INTEGER NOT NULL DEFAULT 1;

ALTER TABLE meal_items
    ADD COLUMN day_index INTEGER NOT NULL DEFAULT 1;
