-- 订单超时与库存回补。需数据库账号拥有 EVENT/TRIGGER 权限。
SET GLOBAL event_scheduler = ON;
DROP TRIGGER IF EXISTS trg_ticket_order_cancel_restore;
DROP TRIGGER IF EXISTS trg_hotel_order_cancel_restore;
DROP EVENT IF EXISTS ev_cancel_expired_orders;
DELIMITER $$
CREATE TRIGGER trg_ticket_order_cancel_restore AFTER UPDATE ON ticket_order FOR EACH ROW
BEGIN
  IF OLD.status='pending' AND NEW.status='cancelled' THEN
    UPDATE ticket SET stock=stock+OLD.quantity WHERE id=OLD.ticket_id;
  END IF;
END$$
CREATE TRIGGER trg_hotel_order_cancel_restore AFTER UPDATE ON hotel_order FOR EACH ROW
BEGIN
  IF OLD.status='pending' AND NEW.status='cancelled' THEN
    UPDATE hotel_room SET stock=stock+OLD.quantity WHERE id=OLD.room_id;
  END IF;
END$$
CREATE EVENT ev_cancel_expired_orders ON SCHEDULE EVERY 1 MINUTE DO
BEGIN
  UPDATE ticket_order SET status='cancelled',update_time=NOW() WHERE status='pending' AND create_time<DATE_SUB(NOW(),INTERVAL 15 MINUTE);
  UPDATE hotel_order SET status='cancelled',update_time=NOW() WHERE status='pending' AND create_time<DATE_SUB(NOW(),INTERVAL 15 MINUTE);
END$$
DELIMITER ;
