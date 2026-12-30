-- FR-007: Seed curated Vietnam destinations (OPEN-002: Vietnam first, schema stays international-ready).
-- Each insert is guarded by name so the migration is safe if rows already exist.

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Đà Nẵng', 'Việt Nam', 'Duyên hải Nam Trung Bộ',
       'Thành phố biển miền Trung với bãi biển Mỹ Khê, Cầu Rồng và Bà Nà Hills.',
       'https://picsum.photos/seed/da-nang/800/600', 16.0544068, 108.2021667, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Đà Nẵng');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Đà Lạt', 'Việt Nam', 'Tây Nguyên',
       'Thành phố ngàn hoa trên cao nguyên Lâm Viên, khí hậu mát mẻ quanh năm.',
       'https://picsum.photos/seed/da-lat/800/600', 11.9404192, 108.4583132, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Đà Lạt');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Phú Quốc', 'Việt Nam', 'Đồng bằng sông Cửu Long',
       'Đảo lớn nhất Việt Nam với bãi biển cát trắng, hoàng hôn và nước mắm truyền thống.',
       'https://picsum.photos/seed/phu-quoc/800/600', 10.2898790, 103.9840200, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Phú Quốc');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Hà Nội', 'Việt Nam', 'Đồng bằng sông Hồng',
       'Thủ đô nghìn năm văn hiến với phố cổ, hồ Hoàn Kiếm và ẩm thực đường phố.',
       'https://picsum.photos/seed/ha-noi/800/600', 21.0277644, 105.8341598, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Hà Nội');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'TP. Hồ Chí Minh', 'Việt Nam', 'Đông Nam Bộ',
       'Trung tâm kinh tế năng động với nhà thờ Đức Bà, chợ Bến Thành và bảo tàng lịch sử.',
       'https://picsum.photos/seed/ho-chi-minh/800/600', 10.8230990, 106.6296640, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'TP. Hồ Chí Minh');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Hội An', 'Việt Nam', 'Duyên hải Nam Trung Bộ',
       'Phố cổ di sản thế giới với đèn lồng, thuyền trên sông Hoài và làng nghề thủ công.',
       'https://picsum.photos/seed/hoi-an/800/600', 15.8800584, 108.3380469, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Hội An');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Sa Pa', 'Việt Nam', 'Tây Bắc Bộ',
       'Thị trấn vùng cao với ruộng bậc thang, chợ phiên và đỉnh Fansipan.',
       'https://picsum.photos/seed/sa-pa/800/600', 22.3363608, 103.8437852, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Sa Pa');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Nha Trang', 'Việt Nam', 'Duyên hải Nam Trung Bộ',
       'Thành phố du lịch biển Khánh Hòa với vịnh xanh, đảo Hòn Mun và tháp Bà Ponagar.',
       'https://picsum.photos/seed/nha-trang/800/600', 12.2387911, 109.1967488, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Nha Trang');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Huế', 'Việt Nam', 'Bắc Trung Bộ',
       'Cố đô với Đại Nội, lăng tẩm các vị vua Nguyễn và ẩm thực cung đình.',
       'https://picsum.photos/seed/hue/800/600', 16.4637118, 107.5908094, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Huế');

INSERT INTO destination (name, country, region, description, image_url, latitude, longitude, created_at, updated_at)
SELECT 'Vũng Tàu', 'Việt Nam', 'Đông Nam Bộ',
       'Thành phố biển gần TP. Hồ Chí Minh với tượng Chúa Kitô Vua và hải đăng cổ.',
       'https://picsum.photos/seed/vung-tau/800/600', 10.3460283, 107.0842600, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM destination WHERE name = 'Vũng Tàu');
