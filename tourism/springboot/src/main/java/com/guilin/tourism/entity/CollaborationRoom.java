package com.guilin.tourism.entity;
import lombok.Data;
@Data public class CollaborationRoom {
 private String id; private Long ownerId; private String inviteCode; private Long version; private String stateJson;
}
