-- What the first-run setup asks. Everyone sees it once, so nobody starts as done.
ALTER TABLE members
    ADD COLUMN experience    VARCHAR(20),
    ADD COLUMN training_days INTEGER CHECK (training_days BETWEEN 1 AND 7),
    ADD COLUMN setup_done_at TIMESTAMPTZ;
