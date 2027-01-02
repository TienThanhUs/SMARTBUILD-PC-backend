-- Thêm 3 case trắng vào database. Chạy lại nhiều lần cũng không bị trùng.
INSERT INTO products (category_id, name, brand, price, stock_quantity, status, image_url, color, specs)
SELECT (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Montech XR White (Kèm 3 fan ARGB)', 'Montech', 1390000, 20, 'ACTIVE', '/pc/case_xrw.webp', 'Trắng', '{"formFactor": "ATX Mid Tower", "supportedMotherboards": ["ATX", "Micro-ATX", "Mini-ITX"], "maxGpuLengthMm": 420, "maxCpuCoolerHeightMm": 175, "radiatorSupportTop": "360mm", "sidePanel": "Kính cường lực Panoramic", "includedFans": 3}'::jsonb
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Vỏ Case Montech XR White (Kèm 3 fan ARGB)');
INSERT INTO products (category_id, name, brand, price, stock_quantity, status, image_url, color, specs)
SELECT (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case HYTE Y70 Snow White', 'HYTE', 6290000, 20, 'ACTIVE', '/pc/case_y70.webp', 'Trắng', '{"formFactor": "ATX Dual-Chamber Mid Tower", "supportedMotherboards": ["E-ATX", "ATX", "Micro-ATX", "Mini-ITX"], "maxGpuLengthMm": 422, "maxCpuCoolerHeightMm": 180, "radiatorSupportTop": "360mm", "sidePanel": "Kính cường lực ba mặt", "includedFans": 0}'::jsonb
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Vỏ Case HYTE Y70 Snow White');
INSERT INTO products (category_id, name, brand, price, stock_quantity, status, image_url, color, specs)
SELECT (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Xigmatek Cubi II Arctic', 'Xigmatek', 1190000, 20, 'ACTIVE', '/pc/case_cubi2.webp', 'Trắng', '{"formFactor": "ATX Dual-Chamber Mid Tower", "supportedMotherboards": ["E-ATX", "ATX", "Micro-ATX", "Mini-ITX"], "maxGpuLengthMm": 370, "maxCpuCoolerHeightMm": 165, "radiatorSupportTop": "360mm", "sidePanel": "Kính cường lực ba mặt", "includedFans": 0}'::jsonb
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Vỏ Case Xigmatek Cubi II Arctic');
