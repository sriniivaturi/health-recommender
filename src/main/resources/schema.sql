-- ============================================================
-- Health Recommender Schema
-- Run this manually before starting the application
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Products
CREATE TABLE IF NOT EXISTS products (
    id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name          VARCHAR(255)   NOT NULL,
    brand         VARCHAR(100),
    category      VARCHAR(100),
    description   TEXT,
    calories      INT,
    protein_g     DECIMAL(6,2)   DEFAULT 0,
    fiber_g       DECIMAL(6,2)   DEFAULT 0,
    sugar_g       DECIMAL(6,2)   DEFAULT 0,
    fat_g         DECIMAL(6,2)   DEFAULT 0,
    is_organic    BOOLEAN        DEFAULT FALSE,
    price         DECIMAL(8,2)   NOT NULL,
    image_url     VARCHAR(500),
    created_at    TIMESTAMP      DEFAULT NOW()
);

-- Coupons
CREATE TABLE IF NOT EXISTS coupons (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id     UUID REFERENCES products(id) ON DELETE CASCADE,
    code           VARCHAR(50) UNIQUE NOT NULL,
    discount_pct   INT            NOT NULL CHECK (discount_pct BETWEEN 1 AND 100),
    valid_from     DATE           NOT NULL DEFAULT CURRENT_DATE,
    valid_until    DATE           NOT NULL,
    min_purchase   DECIMAL(8,2)   DEFAULT 0,
    is_active      BOOLEAN        DEFAULT TRUE,
    created_at     TIMESTAMP      DEFAULT NOW()
);

-- ============================================================
-- Sample Data
-- ============================================================

INSERT INTO products (name, brand, category, description, calories, protein_g, fiber_g, sugar_g, fat_g, is_organic, price) VALUES
('Organic Chia Seeds 500g',     'NutriNature',  'Seeds',    'Cold-pressed organic chia seeds, rich in omega-3 and fiber',         120, 4.0,  10.0, 0.0,  7.0,  TRUE,  12.99),
('High Fiber Oat Bran',         'WholeFoods',   'Grains',   'Raw oat bran with 15g fiber per serving, no additives',              150, 7.0,  15.0, 1.0,  3.0,  FALSE,  8.49),
('Organic Lentil Pasta 400g',   'GreenLeaf',    'Pasta',    'Gluten-free lentil pasta, high protein and fiber',                   330, 25.0, 11.0, 2.0,  2.5,  TRUE,  5.99),
('Psyllium Husk Powder',        'PureHarvest',  'Supplements','100% natural psyllium husk, 7g fiber per teaspoon',                 35,  0.1,  7.0,  0.0,  0.1,  FALSE,  9.99),
('Protein Granola Bars x6',     'FitSnack',     'Snacks',   'High protein low sugar granola bars with almonds',                   210, 20.0, 4.0,  3.0,  8.0,  FALSE, 14.99),
('Organic Flaxseed Meal',       'NutriNature',  'Seeds',    'Ground organic flaxseed, excellent source of fiber and omega-3',     150, 5.0,  8.0,  0.3,  10.0, TRUE,   7.49),
('Whey Protein Isolate 1kg',    'ProScience',   'Protein',  'Ultra pure whey isolate, 30g protein per serving, 1g sugar',         130, 30.0, 0.0,  1.0,  1.0,  FALSE, 49.99),
('Black Bean Chips 150g',       'CrunchNatural','Snacks',   'Baked black bean chips, high fiber savory snack',                    140, 5.0,  6.0,  1.0,  5.0,  FALSE,  4.99),
('Organic Quinoa 1kg',          'GreenLeaf',    'Grains',   'Complete protein grain, all nine essential amino acids',             222, 8.0,  5.0,  1.0,  3.5,  TRUE,  11.99),
('Kale & Spinach Powder',       'SuperGreens',  'Supplements','Freeze-dried greens blend, 30 servings per pack',                   25,  2.0,  3.0,  1.0,  0.2,  TRUE,  19.99);

INSERT INTO coupons (product_id, code, discount_pct, valid_until, min_purchase) VALUES
((SELECT id FROM products WHERE name = 'Organic Chia Seeds 500g'),   'CHIA20',    20, CURRENT_DATE + INTERVAL '30 days', 10.00),
((SELECT id FROM products WHERE name = 'High Fiber Oat Bran'),        'FIBER15',   15, CURRENT_DATE + INTERVAL '14 days',  5.00),
((SELECT id FROM products WHERE name = 'Protein Granola Bars x6'),    'PROTEIN10', 10, CURRENT_DATE + INTERVAL '60 days', 12.00),
((SELECT id FROM products WHERE name = 'Whey Protein Isolate 1kg'),   'WHEY25',    25, CURRENT_DATE + INTERVAL '7 days',  40.00),
((SELECT id FROM products WHERE name = 'Organic Quinoa 1kg'),         'QUINOA15',  15, CURRENT_DATE + INTERVAL '45 days',  8.00),
((SELECT id FROM products WHERE name = 'Kale & Spinach Powder'),      'GREENS20',  20, CURRENT_DATE + INTERVAL '21 days', 15.00);
