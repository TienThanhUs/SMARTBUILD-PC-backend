-- Enrich brand & color for the 60 seeded components so brand keyword search and AI preferredColor work cleanly.
UPDATE products SET brand = 'Intel', color = 'Bạc' WHERE id BETWEEN 1 AND 6 AND brand IS NULL;
UPDATE products SET brand = 'AMD', color = 'Bạc' WHERE id BETWEEN 7 AND 8 AND brand IS NULL;

UPDATE products SET brand = 'MSI', color = 'Đen' WHERE id IN (9, 11, 12, 13, 14, 16, 25, 28, 30, 33, 35, 37) AND brand IS NULL;
UPDATE products SET brand = 'Gigabyte', color = 'Đen' WHERE id IN (10, 27, 29) AND brand IS NULL;
UPDATE products SET brand = 'ASUS', color = 'Đen' WHERE id IN (15, 26, 31) AND brand IS NULL;

UPDATE products SET brand = 'Kingston', color = 'Đen' WHERE id IN (17, 18, 21, 40, 41) AND brand IS NULL;
UPDATE products SET brand = 'Corsair', color = 'Đen' WHERE id IN (19, 22, 34, 36, 38, 39, 50) AND brand IS NULL;
UPDATE products SET brand = 'G.Skill', color = 'Đen' WHERE id IN (20, 23) AND brand IS NULL;
UPDATE products SET brand = 'TEAMGROUP', color = 'Trắng' WHERE id = 24 AND brand IS NULL;

UPDATE products SET brand = 'ASRock', color = 'Đen' WHERE id = 32 AND brand IS NULL;
UPDATE products SET brand = 'Crucial', color = 'Đen' WHERE id = 42 AND brand IS NULL;
UPDATE products SET brand = 'Western Digital', color = 'Đen' WHERE id = 43 AND brand IS NULL;
UPDATE products SET brand = 'Samsung', color = 'Đen' WHERE id BETWEEN 44 AND 46 AND brand IS NULL;

UPDATE products SET brand = 'Montech', color = 'Đen' WHERE id BETWEEN 47 AND 49 AND brand IS NULL;
UPDATE products SET brand = 'NZXT', color = 'Đen' WHERE id IN (51, 60) AND brand IS NULL;
UPDATE products SET brand = 'Lian Li', color = 'Đen' WHERE id = 52 AND brand IS NULL;
UPDATE products SET brand = 'NZXT', color = 'Trắng' WHERE id = 53 AND brand IS NULL;

UPDATE products SET brand = 'DeepCool', color = 'Đen' WHERE id IN (54, 57, 59) AND brand IS NULL;
UPDATE products SET brand = 'Thermalright', color = 'Đen' WHERE id IN (55, 56, 58) AND brand IS NULL;
