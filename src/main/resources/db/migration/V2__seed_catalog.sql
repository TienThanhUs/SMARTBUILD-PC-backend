-- Seed 8 danh mục chuẩn hóa và 60 linh kiện từ smartbuild_components_60.json
-- Giá trị mặc định theo thống nhất: stock_quantity = 20, status = 'ACTIVE', brand/description/color = NULL.

INSERT INTO categories (code, name, description) VALUES
  ('CPU', 'CPU / Vi xử lý', 'Bộ vi xử lý máy tính'),
  ('MAINBOARD', 'Bo mạch chủ', 'Mainboard / Motherboard'),
  ('RAM', 'Bộ nhớ RAM', 'RAM DDR4 / DDR5'),
  ('GPU', 'Card đồ họa', 'VGA / GPU rời'),
  ('PSU', 'Nguồn máy tính', 'Bộ nguồn PSU'),
  ('STORAGE', 'Ổ cứng SSD', 'Lưu trữ SSD / NVMe'),
  ('CASE', 'Vỏ máy tính', 'Case PC'),
  ('COOLER', 'Tản nhiệt', 'Tản nhiệt khí / nước')
ON CONFLICT (code) DO NOTHING;

INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (1, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i3-12100F (Up to 4.30GHz, 4 Nhân 8 Luồng)', NULL, 1990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1555680202-c86f0e12f086?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":4,"threads":8,"baseClock":"3.3 GHz","boostClock":"4.3 GHz","tdp":58,"ramSupport":["DDR4","DDR5"],"hasIgpu":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (2, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i5-12400F (Up to 4.40GHz, 6 Nhân 12 Luồng)', NULL, 2690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1591799264318-7e6ef8ddb7ea?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":6,"threads":12,"baseClock":"2.5 GHz","boostClock":"4.4 GHz","tdp":65,"ramSupport":["DDR4","DDR5"],"hasIgpu":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (3, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i5-13400F (Up to 4.60GHz, 10 Nhân 16 Luồng)', NULL, 4890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1591799264318-7e6ef8ddb7ea?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":10,"threads":16,"baseClock":"2.5 GHz","boostClock":"4.6 GHz","tdp":65,"ramSupport":["DDR4","DDR5"],"hasIgpu":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (4, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i5-14400F (Up to 4.70GHz, 10 Nhân 16 Luồng)', NULL, 5190000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1555680202-c86f0e12f086?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":10,"threads":16,"baseClock":"2.5 GHz","boostClock":"4.7 GHz","tdp":65,"ramSupport":["DDR4","DDR5"],"hasIgpu":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (5, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i5-13600K (Up to 5.10GHz, 14 Nhân 20 Luồng)', NULL, 6990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1555680202-c86f0e12f086?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":14,"threads":20,"baseClock":"3.5 GHz","boostClock":"5.1 GHz","tdp":125,"ramSupport":["DDR4","DDR5"],"hasIgpu":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (6, (SELECT id FROM categories WHERE code = 'CPU'), 'Intel Core i7-14700K (Up to 5.60GHz, 20 Nhân 28 Luồng)', NULL, 10890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1555680202-c86f0e12f086?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","cores":20,"threads":28,"baseClock":"3.4 GHz","boostClock":"5.6 GHz","tdp":125,"ramSupport":["DDR4","DDR5"],"hasIgpu":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (7, (SELECT id FROM categories WHERE code = 'CPU'), 'AMD Ryzen 5 5600 (Up to 4.40GHz, 6 Nhân 12 Luồng)', NULL, 2790000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1591799264318-7e6ef8ddb7ea?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"AM4","cores":6,"threads":12,"baseClock":"3.5 GHz","boostClock":"4.4 GHz","tdp":65,"ramSupport":["DDR4"],"hasIgpu":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (8, (SELECT id FROM categories WHERE code = 'CPU'), 'AMD Ryzen 7 7800X3D (Up to 5.00GHz, 8 Nhân 16 Luồng, 3D V-Cache)', NULL, 9990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1591799264318-7e6ef8ddb7ea?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"AM5","cores":8,"threads":16,"baseClock":"4.2 GHz","boostClock":"5.0 GHz","tdp":120,"ramSupport":["DDR5"],"hasIgpu":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (9, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI PRO H610M-G DDR4', NULL, 1790000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","chipset":"H610","formFactor":"Micro-ATX","ramType":"DDR4","ramSlots":2,"maxRamGb":64,"pcieGen":"PCIe 4.0","m2Slots":1,"hasWifi":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (10, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard Gigabyte B760M GAMING PLUS WIFI DDR4', NULL, 3190000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","chipset":"B760","formFactor":"Micro-ATX","ramType":"DDR4","ramSlots":4,"maxRamGb":128,"pcieGen":"PCIe 4.0","m2Slots":2,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (11, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI B760 GAMING PLUS WIFI DDR5', NULL, 3990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","chipset":"B760","formFactor":"ATX","ramType":"DDR5","ramSlots":4,"maxRamGb":192,"pcieGen":"PCIe 4.0","m2Slots":2,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (12, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI MAG B760 TOMAHAWK WIFI DDR5', NULL, 5290000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","chipset":"B760","formFactor":"ATX","ramType":"DDR5","ramSlots":4,"maxRamGb":192,"pcieGen":"PCIe 5.0","m2Slots":3,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (13, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI PRO Z790-A MAX WIFI DDR5', NULL, 6490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"LGA1700","chipset":"Z790","formFactor":"ATX","ramType":"DDR5","ramSlots":4,"maxRamGb":192,"pcieGen":"PCIe 5.0","m2Slots":4,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (14, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI B450M-A PRO MAX II', NULL, 1390000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"AM4","chipset":"B450","formFactor":"Micro-ATX","ramType":"DDR4","ramSlots":2,"maxRamGb":64,"pcieGen":"PCIe 3.0","m2Slots":1,"hasWifi":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (15, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard Asus PRIME B550M-A WIFI II', NULL, 2690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"AM4","chipset":"B550","formFactor":"Micro-ATX","ramType":"DDR4","ramSlots":4,"maxRamGb":128,"pcieGen":"PCIe 4.0","m2Slots":2,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (16, (SELECT id FROM categories WHERE code = 'MAINBOARD'), 'Mainboard MSI MAG B650 TOMAHAWK WIFI DDR5', NULL, 5490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"socket":"AM5","chipset":"B650","formFactor":"ATX","ramType":"DDR5","ramSlots":4,"maxRamGb":192,"pcieGen":"PCIe 4.0","m2Slots":3,"hasWifi":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (17, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM Kingston FURY Beast 8GB (1x8GB) DDR4 3200MHz', NULL, 450000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR4","capacityGb":8,"modules":"1x8GB","busSpeed":3200,"casLatency":16,"voltage":"1.35V","rgb":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (18, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM Kingston FURY Beast 16GB (2x8GB) DDR4 3200MHz', NULL, 890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR4","capacityGb":16,"modules":"2x8GB","busSpeed":3200,"casLatency":16,"voltage":"1.35V","rgb":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (19, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM Corsair Vengeance LPX 16GB (2x8GB) DDR4 3200MHz', NULL, 950000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR4","capacityGb":16,"modules":"2x8GB","busSpeed":3200,"casLatency":16,"voltage":"1.35V","rgb":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (20, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM G.Skill Ripjaws V 32GB (2x16GB) DDR4 3200MHz', NULL, 1690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR4","capacityGb":32,"modules":"2x16GB","busSpeed":3200,"casLatency":16,"voltage":"1.35V","rgb":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (21, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM Kingston FURY Beast 16GB (2x8GB) DDR5 5600MHz', NULL, 1590000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR5","capacityGb":16,"modules":"2x8GB","busSpeed":5600,"casLatency":36,"voltage":"1.25V","rgb":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (22, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM Corsair Vengeance RGB 32GB (2x16GB) DDR5 6000MHz', NULL, 2890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR5","capacityGb":32,"modules":"2x16GB","busSpeed":6000,"casLatency":36,"voltage":"1.35V","rgb":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (23, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM G.Skill Trident Z5 Neo RGB 32GB (2x16GB) DDR5 6000MHz', NULL, 3290000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR5","capacityGb":32,"modules":"2x16GB","busSpeed":6000,"casLatency":30,"voltage":"1.35V","rgb":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (24, (SELECT id FROM categories WHERE code = 'RAM'), 'RAM TEAMGROUP T-Force Delta RGB 32GB (2x16GB) DDR5 6000MHz White', NULL, 2790000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1562976540-1502c2145186?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"ramType":"DDR5","capacityGb":32,"modules":"2x16GB","busSpeed":6000,"casLatency":38,"voltage":"1.35V","rgb":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (25, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA MSI GeForce RTX 3060 Ventus 2X 12G OC', NULL, 6990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 3060","vramGb":12,"vramType":"GDDR6","lengthMm":235,"recommendedPsuWattage":550,"powerPin":"1x 8-pin","slots":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (26, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA Asus Dual GeForce RTX 4060 EVO OC 8GB GDDR6', NULL, 7990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4060","vramGb":8,"vramType":"GDDR6","lengthMm":227,"recommendedPsuWattage":550,"powerPin":"1x 8-pin","slots":2.5}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (27, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA Gigabyte GeForce RTX 4060 Ti GAMING OC 8GB', NULL, 10490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4060 Ti","vramGb":8,"vramType":"GDDR6","lengthMm":281,"recommendedPsuWattage":550,"powerPin":"1x 8-pin","slots":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (28, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA MSI GeForce RTX 4070 SUPER 12G VENTUS 2X OC', NULL, 16990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4070 SUPER","vramGb":12,"vramType":"GDDR6X","lengthMm":242,"recommendedPsuWattage":650,"powerPin":"1x 16-pin (12VHPWR)","slots":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (29, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA Gigabyte GeForce RTX 4070 SUPER WINDFORCE OC 12GB', NULL, 17490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4070 SUPER","vramGb":12,"vramType":"GDDR6X","lengthMm":261,"recommendedPsuWattage":650,"powerPin":"1x 16-pin (12VHPWR)","slots":2.5}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (30, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA MSI GeForce RTX 4070 Ti SUPER 16G VENTUS 3X BLACK OC', NULL, 22890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4070 Ti SUPER","vramGb":16,"vramType":"GDDR6X","lengthMm":308,"recommendedPsuWattage":750,"powerPin":"1x 16-pin (12VHPWR)","slots":3}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (31, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA Asus TUF Gaming GeForce RTX 4080 SUPER 16GB GDDR6X', NULL, 28990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"GeForce RTX 4080 SUPER","vramGb":16,"vramType":"GDDR6X","lengthMm":348,"recommendedPsuWattage":850,"powerPin":"1x 16-pin (12VHPWR)","slots":3.65}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (32, (SELECT id FROM categories WHERE code = 'GPU'), 'VGA ASRock Radeon RX 6600 Challenger D 8GB GDDR6', NULL, 4990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372775-e229f172b9d7?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"chipset":"Radeon RX 6600","vramGb":8,"vramType":"GDDR6","lengthMm":269,"recommendedPsuWattage":500,"powerPin":"1x 8-pin","slots":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (33, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính MSI MAG A650BN 650W 80 Plus Bronze', NULL, 1290000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":650,"efficiency":"80 Plus Bronze","modularity":"Non-Modular","formFactor":"ATX","pcie5Support":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (34, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính Corsair CX650M 650W 80 Plus Bronze Semi-Modular', NULL, 1490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":650,"efficiency":"80 Plus Bronze","modularity":"Semi-Modular","formFactor":"ATX","pcie5Support":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (35, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính MSI MAG A750GL PCIE5 750W 80 Plus Gold ATX 3.0', NULL, 2390000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":750,"efficiency":"80 Plus Gold","modularity":"Fully Modular","formFactor":"ATX","pcie5Support":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (36, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính Corsair RM750e 750W 80 Plus Gold ATX 3.0 Fully Modular', NULL, 2690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":750,"efficiency":"80 Plus Gold","modularity":"Fully Modular","formFactor":"ATX","pcie5Support":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (37, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính MSI MAG A850GL PCIE5 850W 80 Plus Gold ATX 3.0', NULL, 2890000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":850,"efficiency":"80 Plus Gold","modularity":"Fully Modular","formFactor":"ATX","pcie5Support":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (38, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính Corsair RM850e 850W 80 Plus Gold ATX 3.0 Fully Modular', NULL, 3290000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":850,"efficiency":"80 Plus Gold","modularity":"Fully Modular","formFactor":"ATX","pcie5Support":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (39, (SELECT id FROM categories WHERE code = 'PSU'), 'Nguồn máy tính Corsair RM1000e 1000W 80 Plus Gold ATX 3.0 Fully Modular', NULL, 4190000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372634-32705e3bf49c?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"wattage":1000,"efficiency":"80 Plus Gold","modularity":"Fully Modular","formFactor":"ATX","pcie5Support":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (40, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Kingston NV2 500GB M.2 2280 NVMe PCIe 4.0', NULL, 990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":500,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":3500,"writeSpeed":2100,"dramCache":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (41, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Kingston NV2 1TB M.2 2280 NVMe PCIe 4.0', NULL, 1490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":1000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":3500,"writeSpeed":2100,"dramCache":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (42, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Crucial P3 Plus 1TB M.2 2280 PCIe 4.0 NVMe', NULL, 1690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":1000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":5000,"writeSpeed":4200,"dramCache":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (43, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD WD Black SN770 1TB M.2 2280 PCIe 4.0 NVMe', NULL, 1990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":1000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":5150,"writeSpeed":4900,"dramCache":false}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (44, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Samsung 980 PRO 1TB M.2 2280 PCIe 4.0 NVMe', NULL, 2390000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":1000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":7000,"writeSpeed":5000,"dramCache":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (45, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Samsung 990 PRO 1TB M.2 2280 PCIe 4.0 NVMe', NULL, 2690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":1000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":7450,"writeSpeed":6900,"dramCache":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (46, (SELECT id FROM categories WHERE code = 'STORAGE'), 'Ổ cứng SSD Samsung 990 PRO 2TB M.2 2280 PCIe 4.0 NVMe', NULL, 4590000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1597872200969-2b65d56bd16b?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"capacityGb":2000,"formFactor":"M.2 2280","interface":"PCIe 4.0 x4 NVMe","readSpeed":7450,"writeSpeed":6900,"dramCache":true}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (47, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Montech AIR 100 ARGB Black (Kèm 4 fan ARGB)', NULL, 1150000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"Micro-ATX Mid Tower","supportedMotherboards":["Micro-ATX","Mini-ITX"],"maxGpuLengthMm":330,"maxCpuCoolerHeightMm":161,"radiatorSupportTop":"240mm","sidePanel":"Kính cường lực","includedFans":4}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (48, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Montech AIR 903 MAX Black (Kèm 4 fan cao cấp)', NULL, 1690000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Mid Tower","supportedMotherboards":["E-ATX","ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":400,"maxCpuCoolerHeightMm":180,"radiatorSupportTop":"360mm","sidePanel":"Kính cường lực","includedFans":4}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (49, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Montech XR Black (Bể cá kính cường lực góc cong)', NULL, 1390000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Mid Tower","supportedMotherboards":["ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":420,"maxCpuCoolerHeightMm":175,"radiatorSupportTop":"360mm","sidePanel":"Kính cường lực Panoramic","includedFans":3}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (50, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Corsair 4000D Airflow Black', NULL, 2190000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Mid Tower","supportedMotherboards":["ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":360,"maxCpuCoolerHeightMm":170,"radiatorSupportTop":"280mm / 240mm","sidePanel":"Kính cường lực","includedFans":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (51, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case NZXT H5 Flow Black (2024 Edition)', NULL, 2150000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Mid Tower","supportedMotherboards":["ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":365,"maxCpuCoolerHeightMm":165,"radiatorSupportTop":"240mm","sidePanel":"Kính cường lực","includedFans":2}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (52, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case Lian Li LANCOOL 216 RGB Black (Kèm 2 fan 160mm)', NULL, 2490000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Mid Tower","supportedMotherboards":["E-ATX","ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":392,"maxCpuCoolerHeightMm":180,"radiatorSupportTop":"360mm","sidePanel":"Kính cường lực","includedFans":3}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (53, (SELECT id FROM categories WHERE code = 'CASE'), 'Vỏ Case NZXT H9 Flow White Dual-Chamber', NULL, 3990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1587202372616-b43abea06c2a?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"formFactor":"ATX Dual-Chamber Mid Tower","supportedMotherboards":["ATX","Micro-ATX","Mini-ITX"],"maxGpuLengthMm":435,"maxCpuCoolerHeightMm":165,"radiatorSupportTop":"360mm","sidePanel":"Kính cường lực kép","includedFans":4}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (54, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt khí DeepCool AK400 4 ống đồng', NULL, 650000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"Air Cooler","heightMm":155,"fanRpm":1850,"noiseLevelDb":29,"maxTdpSupport":220,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (55, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt khí Thermalright Peerless Assassin 120 SE', NULL, 790000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"Air Cooler (Tháp đôi)","heightMm":155,"fanRpm":1550,"noiseLevelDb":25.6,"maxTdpSupport":245,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (56, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt khí Thermalright Phantom Spirit 120 SE ARGB', NULL, 950000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"Air Cooler (Tháp đôi 7 ống)","heightMm":154,"fanRpm":1500,"noiseLevelDb":25.6,"maxTdpSupport":280,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (57, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt khí DeepCool AK620 ZERO DARK (All Black)', NULL, 1450000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"Air Cooler (Tháp đôi 6 ống)","heightMm":160,"fanRpm":1850,"noiseLevelDb":28,"maxTdpSupport":260,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (58, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt nước AIO Thermalright Aqua Elite 360 V3 ARGB', NULL, 1390000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"AIO Liquid Cooler 360mm","radiatorSizeMm":360,"fanRpm":1500,"noiseLevelDb":25.6,"maxTdpSupport":300,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (59, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt nước AIO DeepCool LT720 RGB 360mm', NULL, 2990000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"AIO Liquid Cooler 360mm","radiatorSizeMm":360,"fanRpm":2250,"noiseLevelDb":32.9,"maxTdpSupport":300,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;
INSERT INTO products (id, category_id, name, brand, price, stock_quantity, status, image_url, description, color, specs)
VALUES (60, (SELECT id FROM categories WHERE code = 'COOLER'), 'Tản nhiệt nước AIO NZXT Kraken 360 (Màn hình LCD)', NULL, 4290000, 20, 'ACTIVE', 'https://images.unsplash.com/photo-1616423640778-28d1b53229bd?auto=format&fit=crop&w=600&q=80', NULL, NULL, '{"coolerType":"AIO Liquid Cooler 360mm","radiatorSizeMm":360,"fanRpm":1800,"noiseLevelDb":30.6,"maxTdpSupport":320,"supportedSockets":["LGA1700","AM4","AM5","LGA1200"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('products', 'id'), COALESCE((SELECT MAX(id) FROM products), 1), true);
