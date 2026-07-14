package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("ai_chat")
public class AiChat {
    @TableId(type = IdType.AUTO) private Long id;
    private String sessionId;
    private Long userId;
    private String role;
    private String content;
    private LocalDateTime createTime;
}