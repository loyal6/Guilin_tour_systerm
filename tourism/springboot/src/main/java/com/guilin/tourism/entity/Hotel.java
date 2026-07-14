package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @TableName("hotel")
public class Hotel {
    @TableId(type = IdType.AUTO) private Long id;
    private Long merchantId;
    private String name;
    private String type;
    private String province;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String cover;
    private BigDecimal priceMin;
    private BigDecimal priceMax;
    private BigDecimal rating;
    private Integer roomCount;
    private String description;
    private String facilities;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
