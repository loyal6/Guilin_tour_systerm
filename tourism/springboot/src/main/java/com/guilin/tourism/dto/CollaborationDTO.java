package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.*;
@Data public class CollaborationDTO {
 @NotBlank @Pattern(regexp="create|join|proposal|vote|message|generate|publish|confirm|reopen|manual") private String action;
 @NotNull @Min(0) private Long version;
 @Size(max=80) private String title;
 @Size(max=1000) private String text;
 @Size(max=36) private String targetId;
 @Size(max=32) private String inviteCode;
 @javax.validation.Valid @Size(min=1,max=35) private java.util.List<CollaborationWaypointDTO> waypoints;
 @Min(0) private Integer baseRevision;
 private Boolean agree;
}
