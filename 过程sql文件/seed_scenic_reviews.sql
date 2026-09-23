-- 每个真实景点补足 3 条已审核、与景点绑定的演示评价；重复执行不会再次插入。
INSERT INTO comment(user_id,target_id,target_type,content,rating,status,create_time)
SELECT 2,s.id,'spot',CONCAT('在',s.name,'游览体验很好，景色与介绍一致，建议上午早点到达，拍照和步行都更从容。'),5,1,NOW() FROM scenic_spot s
WHERE NOT EXISTS(SELECT 1 FROM comment c WHERE c.target_type='spot' AND c.target_id=s.id)
UNION ALL
SELECT 3,s.id,'spot',CONCAT(s.name,'交通指引比较清楚，现场秩序不错。建议提前查看天气并穿舒适的鞋。'),4,1,NOW() FROM scenic_spot s
WHERE NOT EXISTS(SELECT 1 FROM comment c WHERE c.target_type='spot' AND c.target_id=s.id)
UNION ALL
SELECT 4,s.id,'spot',CONCAT('这次桂林行程专门安排了',s.name,'，实际游览值得推荐，预留两到三小时会比较合适。'),5,1,NOW() FROM scenic_spot s
WHERE NOT EXISTS(SELECT 1 FROM comment c WHERE c.target_type='spot' AND c.target_id=s.id);

INSERT INTO comment(user_id,target_id,target_type,content,rating,status,create_time)
SELECT 5,s.id,'spot',CONCAT(s.name,'的自然与人文特色都很鲜明，工作人员服务也很耐心。'),4,1,NOW() FROM scenic_spot s
WHERE (SELECT COUNT(*) FROM comment c WHERE c.target_type='spot' AND c.target_id=s.id)<3;

INSERT INTO comment(user_id,target_id,target_type,content,rating,status,create_time)
SELECT 6,s.id,'spot',CONCAT('游览',s.name,'时路线安排很顺畅，环境维护得也不错，适合加入桂林旅行日程。'),5,1,NOW() FROM scenic_spot s
WHERE (SELECT COUNT(*) FROM comment c WHERE c.target_type='spot' AND c.target_id=s.id)<3;
