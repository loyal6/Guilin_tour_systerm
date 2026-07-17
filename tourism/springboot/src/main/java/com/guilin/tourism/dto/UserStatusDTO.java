package com.guilin.tourism.dto;

import lombok.Data;
import javax.validation.constraints.*;

@Data
public class UserStatusDTO {
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    private Integer status;
}
