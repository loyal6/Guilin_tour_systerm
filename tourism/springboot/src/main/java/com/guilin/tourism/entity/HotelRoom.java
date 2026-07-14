package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @TableName("hotel_room") public class HotelRoom { @TableId(type=IdType.AUTO) private Long id; private Long hotelId; private Long merchantId; private String roomName; private String bedType; private BigDecimal price; private Integer stock; private Integer breakfast; private Integer status; private String cover; private LocalDateTime createTime; private LocalDateTime updateTime; }
