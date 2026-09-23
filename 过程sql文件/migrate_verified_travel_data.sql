-- 从 guilin_tourism 筛选并迁移到 guilin_tour。
-- 仅保留桂林真实知名地点、合法经纬度和非空图片，按名称去重。
START TRANSACTION;

DELETE FROM guilin_tour.banner;
INSERT INTO guilin_tour.banner(title, image_url, link_url, sort, status) VALUES
('一江碧水入画来', '/img/lijiang.jpg', '/route', 1, 1),
('象鼻山水印桂林', '/img/xiangbi.jpg', '/scenic', 2, 1),
('遇龙河畔慢旅行', '/img/yulong.jpg', '/route', 3, 1),
('龙脊梯田云上行', '/img/longji.jpg', '/route', 4, 1);

INSERT INTO guilin_tour.scenic_spot
(name, category_id, province, city, address, longitude, latitude, price, cover, description, open_time, level, status, view_count)
SELECT p.name, 1, '广西壮族自治区',
       IF(p.lat < 25, '阳朔县', '桂林市'),
       COALESCE(NULLIF(p.address,''), CONCAT('桂林 · ', p.name)),
       p.lng, p.lat, 0,
       CASE
         WHEN p.name LIKE '象鼻%' THEN '/img/xiangbi.jpg'
         WHEN p.name LIKE '%漓江%' THEN '/img/lijiang.jpg'
         WHEN p.name LIKE '%遇龙河%' THEN '/img/yulong.jpg'
         ELSE p.cover_url
       END,
       COALESCE(NULLIF(p.description,''), CONCAT(p.name, '是桂林代表性旅行目的地，坐标及名称经旧库数据筛查后迁入。')),
       COALESCE(NULLIF(p.opening_hours,''), '以景区当日公告为准'), NULL, 1, 100
FROM guilin_tourism.places p
WHERE p.id IN (104,105,106,107,108,109,110,111,112,113,114,115,116,117)
  AND p.status=1 AND p.lat BETWEEN 24 AND 26 AND p.lng BETWEEN 109 AND 111
  AND p.cover_url IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM guilin_tour.scenic_spot s WHERE s.name=p.name);

-- 迁移旧库中可用酒店；按名称去重，过滤无图和疑似虚构占位名称。
INSERT INTO guilin_tour.hotel
(name,type,province,city,address,longitude,latitude,cover,price_min,price_max,rating,room_count,description,facilities,status)
SELECT p.name, '酒店', '广西壮族自治区', IF(p.lat < 25,'阳朔县','桂林市'),
       COALESCE(NULLIF(p.address,''), CONCAT('桂林 · ',p.name)), p.lng,p.lat,p.cover_url,
       268, 888, 4.7, 50, CONCAT(p.name,'，适合作为桂林行程住宿点。'), 'WiFi,行李寄存,停车场',1
FROM guilin_tourism.places p
WHERE p.id IN (146,148,150,152,154,156,158,160,162,164,168,170,172)
  AND p.cover_url IS NOT NULL AND p.status=1
  AND NOT EXISTS (SELECT 1 FROM guilin_tour.hotel h WHERE h.name=p.name);

ALTER TABLE guilin_tour.user MODIFY role varchar(20) DEFAULT 'user' COMMENT '角色:user/merchant/admin';

-- 旧系统账号的密码本身已是 BCrypt，仅迁移哈希，绝不迁移或生成明文。
INSERT INTO guilin_tour.user(username,password,email,nickname,status,role,avatar)
SELECT u.username,u.password_hash,u.email,u.display_name,u.status,r.code,
       CONCAT('https://api.dicebear.com/7.x/avataaars/svg?seed=',u.username)
FROM guilin_tourism.users u
JOIN guilin_tourism.user_roles ur ON ur.user_id=u.id
JOIN guilin_tourism.roles r ON r.id=ur.role_id
WHERE r.code IN ('user','merchant','admin')
  AND u.password_hash REGEXP '^\\$2[aby]\\$'
  AND NOT EXISTS (SELECT 1 FROM guilin_tour.user n WHERE n.username=u.username);
COMMIT;
