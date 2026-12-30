-- FR-008: Seed sample places for curated Vietnam destinations.
-- Each insert is guarded by destination + name so the migration is safe if rows already exist.

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Bãi biển Mỹ Khê', 'BEACH',
       'Bãi biển cát trắng trải dài gần trung tâm thành phố, thích hợp tắm biển và ngắm bình minh.',
       'Võ Nguyên Giáp, Sơn Trà, Đà Nẵng', 16.0615000, 108.2478000, '24/7', 0, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Đà Nẵng'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Bãi biển Mỹ Khê');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Cầu Rồng', 'ATTRACTION',
       'Cây cầu biểu tượng của Đà Nẵng phun lửa và phun nước vào cuối tuần.',
       'Đường Nguyễn Văn Linh, Hải Châu, Đà Nẵng', 16.0612000, 108.2270000, '24/7', 0, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Đà Nẵng'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Cầu Rồng');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Bà Nà Hills', 'ATTRACTION',
       'Khu du lịch trên núi với Cầu Vàng và làng Pháp cổ.',
       'Hòa Ninh, Hòa Vang, Đà Nẵng', 15.9951000, 107.9966000, '08:00-22:00', 900000, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Đà Nẵng'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Bà Nà Hills');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Chùa Cầu', 'ATTRACTION',
       'Cây cầu cổ có mái che, biểu tượng của phố cổ Hội An.',
       'Phố cổ Hội An, Quảng Nam', 15.8771000, 108.3263000, '07:00-21:00', 120000, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Hội An'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Chùa Cầu');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Chợ đêm Hội An', 'SHOPPING',
       'Khu chợ đêm bên sông Hoài với đèn lồng và ẩm thực địa phương.',
       'Nguyễn Hoàng, Minh An, Hội An', 15.8768000, 108.3269000, '17:00-23:00', NULL, FALSE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Hội An'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Chợ đêm Hội An');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Hồ Xuân Hương', 'ATTRACTION',
       'Hồ nước trung tâm Đà Lạt, nơi ngắm hoàng hôn và đi dạo quanh hồ.',
       'Trần Quốc Toản, TP. Đà Lạt', 11.9416000, 108.4450000, '24/7', 0, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Đà Lạt'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Hồ Xuân Hương');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Dinh Bảo Đại', 'ATTRACTION',
       'Dinh thự lịch sử của vua Bảo Đại trên đồi.',
       '12 Trần Hưng Đạo, TP. Đà Lạt', 11.9350000, 108.4420000, '07:00-17:00', 50000, FALSE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Đà Lạt'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Dinh Bảo Đại');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Hồ Hoàn Kiếm', 'ATTRACTION',
       'Hồ nằm giữa trung tâm Hà Nội với đền Ngọc Sơn và cầu Thê Húc.',
       'Phố cổ, Hoàn Kiếm, Hà Nội', 21.0285000, 105.8523000, '24/7', 0, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Hà Nội'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Hồ Hoàn Kiếm');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Bãi Sao', 'BEACH',
       'Bãi biển cát trắng nổi tiếng nhất đảo Phú Quốc.',
       'An Thới, Phú Quốc', 10.0600000, 104.0300000, '24/7', 0, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Phú Quốc'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Bãi Sao');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Chợ Bến Thành', 'SHOPPING',
       'Khu chợ biểu tượng của Sài Gòn với ẩm thực và quà lưu niệm.',
       'Lê Lợi, Quận 1, TP. Hồ Chí Minh', 10.7725000, 106.6980000, '06:00-18:00', NULL, FALSE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'TP. Hồ Chí Minh'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Chợ Bến Thành');

INSERT INTO place (destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)
SELECT d.id, 'Đại Nội Huế', 'ATTRACTION',
       'Kinh thành cổ của triều Nguyễn với hoàng cung và cổng Ngọ Môn.',
       'Đinh Tiên Hoàng, TP. Huế', 16.4698000, 107.5796000, '07:00-17:30', 200000, TRUE, NULL, NOW(6), NOW(6)
FROM destination d
WHERE d.name = 'Huế'
  AND NOT EXISTS (SELECT 1 FROM place p WHERE p.destination_id = d.id AND p.name = 'Đại Nội Huế');
