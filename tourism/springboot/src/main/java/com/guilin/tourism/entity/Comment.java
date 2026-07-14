package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId;
    private Long targetId;
    private String targetType;
    private String content;
    private Integer rating;
    private Integer status;
    private LocalDateTime createTime;
}