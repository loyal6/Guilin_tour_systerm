package com.guilin.tourism.mapper;
import com.guilin.tourism.entity.CollaborationRoom;
import org.apache.ibatis.annotations.*;
import java.util.List;
@Mapper public interface CollaborationRoomMapper {
 @Select("SELECT id,owner_id,invite_code,version,state_json FROM trip_collaboration_room WHERE id=#{id}") CollaborationRoom find(String id);
 @Insert("INSERT INTO trip_collaboration_room(id,owner_id,invite_code,version,state_json) VALUES(#{id},#{ownerId},#{inviteCode},0,#{stateJson})") int create(CollaborationRoom room);
 @Update("UPDATE trip_collaboration_room SET state_json=#{state},version=version+1 WHERE id=#{id} AND version=#{version}") int save(@Param("id") String id,@Param("version") long version,@Param("state") String state);
 @Select("SELECT id,owner_id,invite_code,version,state_json FROM trip_collaboration_room WHERE JSON_SEARCH(state_json,'one',#{uid},NULL,'$.members[*].userId') IS NOT NULL ORDER BY updated_at DESC LIMIT 30") List<CollaborationRoom> mine(String uid);
}
