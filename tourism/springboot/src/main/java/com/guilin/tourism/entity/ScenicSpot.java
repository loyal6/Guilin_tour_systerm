package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @TableName("scenic_spot")
public class ScenicSpot {
    @TableId(type = IdType.AUTO) private Long id;
    private String name;
    private Long categoryId;
    private String province;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private BigDecimal price;
    private String cover;
    private String description;
    private String openTime;
    private String level;
    private Integer status;
    private Integer viewCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}