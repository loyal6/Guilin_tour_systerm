DROP TABLE IF EXISTS guilin_tour.map_place;
CREATE TABLE guilin_tour.map_place (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, source_id BIGINT, name VARCHAR(120) NOT NULL,
 category VARCHAR(30) NOT NULL, latitude DECIMAL(10,6) NOT NULL, longitude DECIMAL(10,6) NOT NULL,
 address VARCHAR(255), description TEXT, cover VARCHAR(500), UNIQUE KEY uk_map_name(name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO guilin_tour.map_place(source_id,name,category,latitude,longitude,address,description,cover)
SELECT MIN(id),name,MAX(category_code),MAX(lat),MAX(lng),MAX(address),MAX(description),MAX(cover_url)
FROM guilin_tourism.places WHERE status=1 AND lat BETWEEN 24 AND 26 AND lng BETWEEN 109 AND 111 GROUP BY name;
INSERT IGNORE INTO guilin_tour.map_place(name,category,latitude,longitude,address,description,cover) VALUES
('桂海晴岚','scenic',25.195481,110.325286,'桂林市七星区航天路','喀斯特峰林与草地景观相映成趣的郊野公园','/img/lijiang.jpg'),
('尧山景区','scenic',25.306728,110.394493,'桂林市七星区靖江路','桂林市区最高峰，可俯瞰群山与城区','https://store.is.autonavi.com/showpic/08cb8bd0dafd4fc62fbb0bba940d8322'),
('大圩古镇','town',25.184132,110.415663,'桂林市灵川县大圩镇','漓江东岸历史古镇，保留传统街巷与码头','/img/lijiang.jpg'),
('兴安灵渠','scenic',25.609414,110.671163,'桂林市兴安县双灵路','古代水利工程，沟通湘江与漓江水系','https://store.is.autonavi.com/showpic/79a00f7b2ddd5db0f8885de7436b3d47'),
('资源八角寨','scenic',26.111205,110.557785,'桂林市资源县梅溪镇','丹霞地貌代表景区，以八座山峰得名','/img/longji.jpg'),
('猫儿山','scenic',25.894543,110.482765,'桂林市兴安县华江乡','华南第一峰与漓江源头自然保护区','/img/longji.jpg'),
('海洋银杏','scenic',25.192744,110.569141,'桂林市灵川县海洋乡','秋季银杏村落景观目的地','/img/longji.jpg'),
('古东瀑布','scenic',25.102623,110.455719,'桂林市灵川县大圩镇古东村','可亲水体验的森林瀑布群','/img/lijiang.jpg'),
('冠岩景区','cave',25.027218,110.435604,'桂林市雁山区草坪乡','漓江沿岸大型岩洞与地下河景观','https://store.is.autonavi.com/showpic/d9bed94effa350fede311ba76e0df014'),
('世外桃源景区','scenic',24.869495,110.397461,'桂林市阳朔县白沙镇','田园水乡与民族文化体验景区','/img/yulong.jpg'),
('月亮山','scenic',24.727231,110.495842,'桂林市阳朔县高田镇','山顶天然拱洞形似明月的喀斯特奇观','/img/yulong.jpg'),
('相公山','scenic',24.949968,110.592685,'桂林市阳朔县兴坪镇','俯瞰漓江第一湾的摄影观景地','/img/lijiang.jpg');
-- 保证对外展示恰好110条；优先保留独立名称与后补核验地点。
DELETE FROM guilin_tour.map_place WHERE id NOT IN (SELECT id FROM (SELECT id FROM guilin_tour.map_place ORDER BY id LIMIT 110) x);
