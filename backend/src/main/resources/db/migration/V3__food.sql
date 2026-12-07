-- Phase 3: food. Built-in foods live in code (FoodCatalog); only household custom foods are stored.

CREATE TABLE custom_foods (
    id              VARCHAR(40) PRIMARY KEY,
    household_id    UUID          NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    name            VARCHAR(80)   NOT NULL,
    category        VARCHAR(20)   NOT NULL,
    kcal            NUMERIC(6, 1) NOT NULL,
    protein         NUMERIC(5, 1) NOT NULL,
    carbs           NUMERIC(5, 1) NOT NULL,
    fat             NUMERIC(5, 1) NOT NULL,
    tags            VARCHAR(200)  NOT NULL DEFAULT '',
    grams_per_piece NUMERIC(7, 1),
    piece_name      VARCHAR(30),
    created_at      TIMESTAMPTZ   NOT NULL
);

CREATE INDEX custom_foods_household_idx ON custom_foods (household_id);

-- Private to each person.
CREATE TABLE food_profiles (
    member_id      UUID PRIMARY KEY REFERENCES members (id) ON DELETE CASCADE,
    rules          VARCHAR(300)  NOT NULL DEFAULT '',
    dislikes       VARCHAR(1500) NOT NULL DEFAULT '',
    activity_level VARCHAR(20)   NOT NULL DEFAULT 'MODERATE',
    goal_pace_pct  NUMERIC(4, 2),
    kcal_target    INTEGER,
    protein_target INTEGER,
    carbs_target   INTEGER,
    fat_target     INTEGER,
    updated_at     TIMESTAMPTZ   NOT NULL
);

-- Shared by the household.
CREATE TABLE recipes (
    id             UUID PRIMARY KEY,
    household_id   UUID          NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    name           VARCHAR(120)  NOT NULL,
    meal_types     VARCHAR(60)   NOT NULL DEFAULT '',
    batch_friendly BOOLEAN       NOT NULL DEFAULT FALSE,
    steps          TEXT,
    notes          VARCHAR(2000),
    source         VARCHAR(10)   NOT NULL,
    created_by     UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    created_at     TIMESTAMPTZ   NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL
);

CREATE INDEX recipes_household_idx ON recipes (household_id);

CREATE TABLE recipe_ingredients (
    id        UUID PRIMARY KEY,
    recipe_id UUID           NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    position  INTEGER        NOT NULL,
    food_id   VARCHAR(40),
    quantity  NUMERIC(10, 3) NOT NULL,
    unit      VARCHAR(10)    NOT NULL,
    label     VARCHAR(200)   NOT NULL
);

CREATE INDEX recipe_ingredients_recipe_idx ON recipe_ingredients (recipe_id);

-- A pot: a recipe cooked on a date at a scale. RESTRICT so a planned recipe can't vanish from the plan.
CREATE TABLE cooks (
    id           UUID PRIMARY KEY,
    household_id UUID          NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    recipe_id    UUID          NOT NULL REFERENCES recipes (id) ON DELETE RESTRICT,
    cook_date    DATE          NOT NULL,
    mode         VARCHAR(10)   NOT NULL,
    scale        NUMERIC(6, 2) NOT NULL,
    total_units  NUMERIC(6, 1),
    unit_name    VARCHAR(30),
    created_by   UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    created_at   TIMESTAMPTZ   NOT NULL
);

CREATE INDEX cooks_household_date_idx ON cooks (household_id, cook_date);
CREATE INDEX cooks_recipe_idx ON cooks (recipe_id);

CREATE TABLE portions (
    id                  UUID PRIMARY KEY,
    cook_id             UUID          NOT NULL REFERENCES cooks (id) ON DELETE CASCADE,
    member_id           UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    eat_date            DATE          NOT NULL,
    meal                VARCHAR(10)   NOT NULL,
    share               NUMERIC(5, 4) NOT NULL,
    status              VARCHAR(10)   NOT NULL,
    replacement_label   VARCHAR(120),
    replacement_kcal    NUMERIC(7, 1),
    replacement_protein NUMERIC(6, 1),
    replacement_carbs   NUMERIC(6, 1),
    replacement_fat     NUMERIC(6, 1),
    updated_by          UUID,
    updated_at          TIMESTAMPTZ
);

-- One planned portion per person per meal.
CREATE UNIQUE INDEX portions_member_meal_uniq ON portions (member_id, eat_date, meal);
CREATE INDEX portions_cook_idx ON portions (cook_id);

-- Private to each person.
CREATE TABLE food_extras (
    id         UUID PRIMARY KEY,
    member_id  UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    eat_date   DATE          NOT NULL,
    meal       VARCHAR(10)   NOT NULL,
    kind       VARCHAR(10)   NOT NULL,
    label      VARCHAR(120)  NOT NULL,
    kcal       NUMERIC(7, 1) NOT NULL,
    protein    NUMERIC(6, 1) NOT NULL,
    carbs      NUMERIC(6, 1) NOT NULL,
    fat        NUMERIC(6, 1) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX food_extras_member_date_idx ON food_extras (member_id, eat_date);

CREATE TABLE shopping_checks (
    id           UUID PRIMARY KEY,
    household_id UUID         NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    week_start   DATE         NOT NULL,
    item_key     VARCHAR(200) NOT NULL
);

CREATE UNIQUE INDEX shopping_checks_uniq ON shopping_checks (household_id, week_start, item_key);

CREATE TABLE shopping_extras (
    id           UUID PRIMARY KEY,
    household_id UUID         NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    week_start   DATE         NOT NULL,
    label        VARCHAR(120) NOT NULL,
    checked      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX shopping_extras_household_week_idx ON shopping_extras (household_id, week_start);
