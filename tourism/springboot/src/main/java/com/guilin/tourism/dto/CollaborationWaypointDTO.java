package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.*;
@Data public class CollaborationWaypointDTO {
 @NotNull @Min(1) private Long id;
 @NotNull @Min(1) @Max(7) private Integer day;
 @NotBlank @Pattern(regexp="(?:[01][0-9]|2[0-3]):[0-5][0-9]") private String time;
 @Size(max=500) private String note;
}
