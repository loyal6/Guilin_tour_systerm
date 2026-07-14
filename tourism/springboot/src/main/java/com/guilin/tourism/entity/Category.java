package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("category")
public class Category {
    @TableId(type = IdType.AUTO) private Long id;
    private String name;
    private String icon;
    private Integer sort;
    private LocalDateTime createTime;
}