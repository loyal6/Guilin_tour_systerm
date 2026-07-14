package com.guilin.tourism.dto;
import lombok.Data;
import java.util.List;

@Data
public class RoutePlanDTO {
    private String title;
    private String description;
    private List<WaypointDTO> waypoints;
    private Integer totalDays;

    @Data
    public static class WaypointDTO {
        private Long uid;
        private String name;
        private Double longitude;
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
