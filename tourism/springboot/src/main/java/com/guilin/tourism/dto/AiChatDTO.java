package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AiChatDTO {
    private String sessionId;
    @NotBlank(message = "消息不能为空")
    @Size(max = 2000, message = "消息长度不能超过2000个字符")
    private String message;
    private Long userId;
}
