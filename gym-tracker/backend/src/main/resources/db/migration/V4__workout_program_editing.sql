-- V4: user editing, version provenance and persisted generation constraints

ALTER TABLE workout_programs
    ADD COLUMN generation_constraints_json VARCHAR(4000);

ALTER TABLE program_versions
    ADD COLUMN origin VARCHAR(30) NOT NULL DEFAULT 'AI_GENERATED';

ALTER TABLE program_adaptation_history
    ADD COLUMN origin VARCHAR(30) NOT NULL DEFAULT 'AI_ADAPTATION';
