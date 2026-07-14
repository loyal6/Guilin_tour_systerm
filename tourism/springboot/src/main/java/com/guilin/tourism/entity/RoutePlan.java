package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @TableName("route_plan")
public class RoutePlan {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId;
    private String title;
    private String description;
    private String waypoints;
    private BigDecimal totalDistance;
    private Integer totalDays;
    private Integer aiGenerated;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}