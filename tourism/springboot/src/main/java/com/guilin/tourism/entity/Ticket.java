package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @TableName("ticket")
public class Ticket {
    @TableId(type = IdType.AUTO) private Long id;
    private Long spotId;
    private String name;
    private String type;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private String description;
    private Integer validDays;
    private Integer status;
    private LocalDateTime createTime;
}