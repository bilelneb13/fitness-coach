-- How long before the workout the person last ate. Null when they didn't say.
ALTER TABLE workout_sessions ADD COLUMN last_meal VARCHAR(12);

UPDATE workout_sessions SET last_meal = 'FASTED' WHERE time_slot = 'FASTED_MORNING';
