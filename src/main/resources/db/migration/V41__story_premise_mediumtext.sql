-- A ready-made world's creator prompt passed TEXT's 64 KB (Echoes of the Turning Wheel, 2026-11-23: "Data too long for
-- column 'premise'" on every new play)
ALTER TABLE dt_story MODIFY premise MEDIUMTEXT NOT NULL;
