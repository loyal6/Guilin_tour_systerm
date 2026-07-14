USE guilin_tour;

-- 门票订单保留来源行程，支付后生成的门票日程回写同一 plan_id。
SET @has_ticket_order_plan = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='ticket_order' AND column_name='plan_id'
);
SET @add_ticket_order_plan = IF(
  @has_ticket_order_plan=0,
  'ALTER TABLE ticket_order ADD COLUMN plan_id BIGINT NULL AFTER user_id',
  'SELECT 1'
);
PREPARE stmt FROM @add_ticket_order_plan;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_ticket_order_plan_index = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='ticket_order' AND index_name='idx_ticket_order_plan'
);
SET @add_ticket_order_plan_index = IF(
  @has_ticket_order_plan_index=0,
  'ALTER TABLE ticket_order ADD KEY idx_ticket_order_plan (plan_id)',
  'SELECT 1'
);
PREPARE stmt FROM @add_ticket_order_plan_index;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 既有路线缺少地点类型时不破坏历史数据；前端导入时按 map_place 名称补全，
-- 新保存路线由 RoutePlanDTO 完整保留 placeType/placeId/visitDate 等字段。
