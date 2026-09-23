UPDATE guilin_tour.scenic_spot SET cover='/img/lijiang.jpg' WHERE name LIKE '%漓江%';
UPDATE guilin_tour.scenic_spot SET cover='/img/xiangbi.jpg' WHERE name LIKE '象鼻%';
UPDATE guilin_tour.scenic_spot SET cover='/img/yulong.jpg' WHERE name LIKE '%遇龙河%';
UPDATE guilin_tour.scenic_spot SET cover='/img/longji.jpg' WHERE name LIKE '%龙脊%';
UPDATE guilin_tour.scenic_spot s JOIN guilin_tourism.places p ON
 (REPLACE(REPLACE(s.name,'桂林',''),'景区','')=REPLACE(REPLACE(p.name,'桂林',''),'景区',''))
 SET s.cover=p.cover_url WHERE (s.cover IS NULL OR s.cover='') AND p.cover_url IS NOT NULL AND p.status=1;
UPDATE guilin_tour.scenic_spot SET cover='https://store.is.autonavi.com/showpic/0ad72477a50f83fb1d6e786e20b3c7c9' WHERE name='两江四湖';
UPDATE guilin_tour.scenic_spot SET cover='https://store.is.autonavi.com/showpic/012d3d536141a7c7c98e102705578006' WHERE name LIKE '%银子岩%';
UPDATE guilin_tour.scenic_spot SET cover='https://store.is.autonavi.com/showpic/897a529e69c80f2d6790c91210dab316' WHERE name LIKE '%独秀峰%';
UPDATE guilin_tour.scenic_spot SET cover='https://store.is.autonavi.com/showpic/5590e1d0aa4c39d3f6b7d70401fee544' WHERE name LIKE '%七星公园%';
UPDATE guilin_tour.scenic_spot SET cover='https://store.is.autonavi.com/showpic/aa4f497ac00fd0038fa3a7b403080ef8' WHERE name LIKE '%叠彩山%';
UPDATE guilin_tour.hotel h JOIN guilin_tourism.places p ON h.name=p.name SET h.cover=p.cover_url WHERE (h.cover IS NULL OR h.cover='') AND p.cover_url IS NOT NULL;
UPDATE guilin_tour.hotel SET cover='https://store.is.autonavi.com/showpic/ebfca2bc3c0fe6689851f19bb5939d62' WHERE name='桂林漓江大瀑布饭店';
UPDATE guilin_tour.hotel SET cover='/img/yulong.jpg' WHERE name LIKE '%阳朔%' OR name LIKE '%漓江渔村%';
UPDATE guilin_tour.hotel SET cover='/img/longji.jpg' WHERE name LIKE '%龙脊%';
UPDATE guilin_tour.travel_guide SET cover='/img/lijiang.jpg' WHERE id=1;
UPDATE guilin_tour.travel_guide SET cover='/img/yulong.jpg' WHERE id=2;
UPDATE guilin_tour.travel_guide SET cover='/img/longji.jpg' WHERE id=3;
