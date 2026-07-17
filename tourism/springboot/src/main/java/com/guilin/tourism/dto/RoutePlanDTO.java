package com.guilin.tourism.dto;
import lombok.Data;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;

@Data
public class RoutePlanDTO {
    @NotBlank(message="行程名称不能为空") @Size(max=100,message="行程名称不能超过100个字符")
    private String title;
    @Size(max=2000,message="行程描述不能超过2000个字符")
    private String description;
    @Valid @Size(max=100,message="行程地点不能超过100个")
    private List<WaypointDTO> waypoints;
    @Min(value=1,message="行程天数至少为1天") @Max(value=30,message="行程天数不能超过30天")
    private Integer totalDays;

    @Data
    public static class WaypointDTO {
        private Long uid;
        @NotBlank(message="地点名称不能为空") @Size(max=100,message="地点名称不能超过100个字符")
        private String name;
        @DecimalMin(value="-180.0",message="经度范围不正确") @DecimalMax(value="180.0",message="经度范围不正确")
        private Double longitude;
        @DecimalMin(value="-90.0",message="纬度范围不正确") @DecimalMax(value="90.0",message="纬度范围不正确")
        private Double latitude;
        private Integer day;
        private String note;
        private Long placeId;
        private Long sourceId;
        private String placeType;
        private String visitDate;
        private String cover;
        private Boolean autoRecommended;
        private String travelAdvice;
        private String transportMode;
        private Double distanceKm;
        private Integer durationMinutes;
        private Integer sortOrder;
    }
}
