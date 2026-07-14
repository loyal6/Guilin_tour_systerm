INSERT INTO guilin_tour.hotel_room(hotel_id,merchant_id,room_name,bed_type,price,stock,breakfast,status,cover)
SELECT id,merchant_id,'山景大床房','1.8米大床',COALESCE(price_min,288),8,1,1,cover FROM guilin_tour.hotel h
WHERE merchant_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM guilin_tour.hotel_room r WHERE r.hotel_id=h.id AND r.room_name='山景大床房');
INSERT INTO guilin_tour.hotel_room(hotel_id,merchant_id,room_name,bed_type,price,stock,breakfast,status,cover)
SELECT id,merchant_id,'舒适双床房','两张1.2米床',COALESCE(price_min,288)+80,6,0,1,cover FROM guilin_tour.hotel h
WHERE merchant_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM guilin_tour.hotel_room r WHERE r.hotel_id=h.id AND r.room_name='舒适双床房');
