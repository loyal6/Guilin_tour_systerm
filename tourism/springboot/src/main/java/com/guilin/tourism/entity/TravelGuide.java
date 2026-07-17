package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("travel_guide")
public class TravelGuide {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId;
    private String title;
    private String cover;
    private String content;
    private Integer viewCount;
    private Integer status;
    @TableField(exist = false) private Long favoriteCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
