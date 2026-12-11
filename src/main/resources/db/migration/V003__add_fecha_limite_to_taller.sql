ALTER TABLE taller ADD COLUMN fecha_limite DATE;

UPDATE taller SET fecha_limite = fecha;

ALTER TABLE taller ALTER COLUMN fecha_limite SET NOT NULL;
