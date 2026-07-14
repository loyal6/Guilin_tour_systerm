package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class AiChatDTO {
    private String sessionId;
    @NotBlank(message = "消息不能为空")
    private String message;
    private Long userId;
}
