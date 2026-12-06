package com.guilin.tourism.service;

import com.alibaba.fastjson2.*;
import com.guilin.tourism.dto.CollaborationDTO;
import com.guilin.tourism.entity.CollaborationRoom;
import com.guilin.tourism.entity.MapPlace;
import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.mapper.CollaborationRoomMapper;
import com.guilin.tourism.mapper.MapPlaceMapper;
import com.guilin.tourism.util.InputSanitizer;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.*;
import java.time.Instant;
import java.util.regex.*;
import java.util.stream.Collectors;

/** Small-room aggregate: each mutation uses DB compare-and-set, never browser-supplied identity. */
@Service public class CollaborationService {
 @Resource private CollaborationRoomMapper rooms;
 @Resource private MapPlaceMapper places;
 @Resource private DeepSeekService ai;
 @Resource private CollaborationEvents events;
 private BusinessException bad(String text) { return new BusinessException(400,text); }
 private JSONObject obj(Object... pairs) { JSONObject o=new JSONObject(); for(int i=0;i<pairs.length;i+=2)o.put((String)pairs[i],pairs[i+1]);return o; }
 private String clean(String s,int max) { String value=InputSanitizer.plainText(s,"内容",max);if(value==null||value.trim().isEmpty())throw bad("请填写内容");return value; }
 private CollaborationRoom room(String id) { if(id==null||!id.matches("[a-f0-9-]{36}"))throw bad("房间编号无效"); CollaborationRoom r=rooms.find(id);if(r==null)throw new BusinessException(404,"房间不存在");return r; }
 private JSONObject state(CollaborationRoom r) { return JSON.parseObject(r.getStateJson()); }
 private boolean member(JSONObject s,Long uid) { if(uid==null)return false;for(Object m:s.getJSONArray("members"))if(uid.toString().equals(((JSONObject)m).getString("userId")))return true;return false; }
 private void requireMember(JSONObject s,Long uid) { if(!member(s,uid))throw new BusinessException(403,"请通过邀请链接加入该房间"); }
 private void owner(CollaborationRoom r,Long uid) { if(!r.getOwnerId().equals(uid))throw new BusinessException(403,"仅房主可以执行此操作"); }
 private void phase(JSONObject s,String phase) { if(!phase.equals(s.getString("phase")))throw bad("当前阶段不支持此操作，请刷新房间"); }
 private JSONObject view(CollaborationRoom r,JSONObject s,Long uid) { JSONObject v=obj("id",r.getId(),"ownerId",r.getOwnerId().toString(),"version",r.getVersion(),"state",s,"myId",uid.toString());if(r.getOwnerId().equals(uid))v.put("inviteCode",r.getInviteCode());return v; }
 private JSONObject persist(CollaborationRoom r,JSONObject s,Long uid) { String json=s.toJSONString();if(json.length()>600000)throw bad("房间数据已达上限，请新建行程");if(rooms.save(r.getId(),r.getVersion(),json)!=1)throw new BusinessException(409,"同行人刚刚更新了房间，请刷新后重试；本次修改未覆盖他人内容");r.setVersion(r.getVersion()+1);events.changed(r.getId());return view(r,s,uid); }
 public Object mine(Long uid) { List<JSONObject> result=new ArrayList<>();for(CollaborationRoom r:rooms.mine(uid.toString())){JSONObject s=state(r);result.add(obj("id",r.getId(),"title",s.getString("title"),"phase",s.getString("phase"),"revision",s.getIntValue("revision")));}return result; }
 public Object read(String id,Long uid) { CollaborationRoom r=room(id);JSONObject s=state(r);requireMember(s,uid);return view(r,s,uid); }
 public Object create(CollaborationDTO dto,Long uid,String username) {
  if(!"create".equals(dto.getAction()))throw bad("操作无效");
  CollaborationRoom r=new CollaborationRoom();r.setId(UUID.randomUUID().toString());r.setOwnerId(uid);r.setVersion(0L);r.setInviteCode(UUID.randomUUID().toString().replace("-",""));
  JSONArray plan=new JSONArray();List<MapPlace> catalog=catalog();String[] baseline={"象鼻山","遇龙河景区","芦笛岩"};for(int i=0;i<3;i++){final String name=baseline[i];MapPlace p=catalog.stream().filter(x->name.equals(x.getName())).findFirst().orElse(null);if(p!=null)plan.add(waypoint(p,i+1,"09:00","初始路线，等待同行需求完善"));}
  JSONObject s=obj("title",clean(dto.getTitle(),80),"phase","DISCUSSION","revision",0,"members",new JSONArray(),"proposals",new JSONArray(),"messages",new JSONArray(),"plan",plan,"confirmations",new JSONObject(),"history",new JSONArray());
  s.getJSONArray("members").add(obj("userId",uid.toString(),"name",clean(username,80)));r.setStateJson(s.toJSONString());rooms.create(r);return view(r,s,uid);
 }
 public Object action(String id,CollaborationDTO dto,Long uid,String username) {
  boolean retry=Arrays.asList("message","vote","proposal","join","manual").contains(dto.getAction());
  for(int attempt=0;attempt<4;attempt++){try{return applyAction(id,dto,uid,username);}catch(BusinessException e){if(!retry||e.getCode()!=409||attempt==3)throw e;}}
  throw bad("房间更新频繁，请稍后重试");
 }
 private Object applyAction(String id,CollaborationDTO dto,Long uid,String username) {
  CollaborationRoom r=room(id);JSONObject s=state(r);String action=dto.getAction();
  if("join".equals(action)) {
   if(dto.getInviteCode()==null||!java.security.MessageDigest.isEqual(r.getInviteCode().getBytes(java.nio.charset.StandardCharsets.UTF_8),dto.getInviteCode().getBytes(java.nio.charset.StandardCharsets.UTF_8)))throw new BusinessException(403,"邀请无效");
   if(member(s,uid))return view(r,s,uid);phase(s,"DISCUSSION");if(s.getJSONArray("members").size()>=12)throw bad("房间最多 12 人");
   s.getJSONArray("members").add(obj("userId",uid.toString(),"name",clean(username,80)));s.put("confirmations",new JSONObject());return persist(r,s,uid);
  }
  requireMember(s,uid);
  if(!Arrays.asList("message","vote","proposal","manual").contains(action)&&r.getVersion().longValue()!=dto.getVersion().longValue())throw new BusinessException(409,"房间已更新，请刷新后重试");
  if("message".equals(action)) {
   JSONArray messages=s.getJSONArray("messages");if(messages.size()>=200)messages.remove(0);messages.add(obj("id",UUID.randomUUID().toString(),"userId",uid.toString(),"name",clean(username,80),"text",clean(dto.getText(),1000),"at",Instant.now().toString()));
  } else if("proposal".equals(action)) {
   if(!"DISCUSSION".equals(s.getString("phase"))){s.put("phase","DISCUSSION");s.put("proposals",new JSONArray());s.put("confirmations",new JSONObject());s.remove("draft");s.remove("summary");}s.put("aiStatus","IDLE");s.remove("aiRunId");if(s.getJSONArray("proposals").size()>=30)throw bad("本轮最多 30 个提议");s.getJSONArray("proposals").add(obj("id",UUID.randomUUID().toString(),"userId",uid.toString(),"name",clean(username,80),"text",clean(dto.getText(),500),"votes",new JSONObject()));
  } else if("vote".equals(action)) {
   phase(s,"DISCUSSION");if(dto.getAgree()==null)throw bad("请选择赞成或反对");JSONObject proposal=null;for(Object p:s.getJSONArray("proposals"))if(((JSONObject)p).getString("id").equals(dto.getTargetId()))proposal=(JSONObject)p;if(proposal==null)throw bad("提议不存在");proposal.getJSONObject("votes").put(uid.toString(),dto.getAgree());
  } else if("generate".equals(action)) {
   return generate(r,s,uid);
  } else if("manual".equals(action)) {
   owner(r,uid);if(dto.getBaseRevision()==null||dto.getBaseRevision()!=s.getIntValue("revision"))throw new BusinessException(409,"路线已被更新，请重新打开编辑器；你的修改未覆盖新版");if(dto.getWaypoints()==null||dto.getWaypoints().isEmpty())throw bad("路线至少需要一个地点");
   Map<Long,MapPlace> available=catalog().stream().collect(Collectors.toMap(MapPlace::getId,p->p));JSONArray plan=new JSONArray();int previousDay=0,previousTime=-1,perDay=0;Set<String> seen=new HashSet<>();
   for(com.guilin.tourism.dto.CollaborationWaypointDTO wp:dto.getWaypoints()){
    int day=wp.getDay();String time=wp.getTime();int minutes=Integer.parseInt(time.substring(0,2))*60+Integer.parseInt(time.substring(3));
    if(day<previousDay||day>previousDay+1||(day==previousDay&&minutes<=previousTime))throw bad("日期需从第1天连续排列，每天时间必须按顺序递增");if(day!=previousDay)perDay=0;if(++perDay>8)throw bad("每天最多安排8个地点");previousDay=day;previousTime=minutes;
    MapPlace place=available.get(wp.getId());if(place==null)throw bad("地点不存在或暂无坐标");if(!seen.add(day+":"+wp.getId()))throw bad("同一天不能重复添加同一地点");plan.add(waypoint(place,day,time,wp.getNote()==null||wp.getNote().trim().isEmpty()?"手动安排":clean(wp.getNote(),500)));
   }
   s.put("plan",plan);s.remove("draft");s.remove("aiRunId");s.put("aiStatus","IDLE");s.put("summarySource","manual");s.put("summary","房主手动调整了路线，请所有成员重新确认。");s.put("revision",s.getIntValue("revision")+1);s.put("phase","CONFIRMING");s.put("confirmations",new JSONObject());JSONArray history=s.getJSONArray("history");if(history.size()>=20)history.remove(0);history.add(obj("revision",s.getIntValue("revision"),"at",Instant.now().toString(),"plan",JSON.parseArray(plan.toJSONString()),"summary",s.getString("summary"),"source","manual"));
  } else if("publish".equals(action)) {
   owner(r,uid);phase(s,"PREVIEW");JSONArray basePlan=s.getJSONArray("plan"),newPlan=s.getJSONArray("draft");if(newPlan==null||newPlan.size()!=basePlan.size())throw bad("该草案超出局部调整范围，请返回讨论重新生成");for(int i=0;i<basePlan.size();i++){JSONObject before=basePlan.getJSONObject(i),after=newPlan.getJSONObject(i);if(!before.getString("id").equals(after.getString("id"))||before.getIntValue("day")!=after.getIntValue("day"))throw bad("该草案改变了地点、日期或顺序，请重新生成局部调整方案");}s.put("plan",s.getJSONArray("draft"));s.remove("draft");s.put("revision",s.getIntValue("revision")+1);s.put("phase","CONFIRMING");s.put("confirmations",new JSONObject());JSONArray history=s.getJSONArray("history");if(history.size()>=20)history.remove(0);history.add(obj("revision",s.getIntValue("revision"),"at",Instant.now().toString(),"plan",JSON.parseArray(s.getJSONArray("plan").toJSONString()),"summary",s.getString("summary")));
  } else if("confirm".equals(action)) {
   phase(s,"CONFIRMING");s.getJSONObject("confirmations").put(uid.toString(),s.getIntValue("revision"));JSONArray history=s.getJSONArray("history");if(!history.isEmpty())history.getJSONObject(history.size()-1).put("confirmations",JSON.parseObject(s.getJSONObject("confirmations").toJSONString()));if(s.getJSONObject("confirmations").size()==s.getJSONArray("members").size()){s.put("phase","CONFIRMED");if(!history.isEmpty())history.getJSONObject(history.size()-1).put("confirmedAt",Instant.now().toString());}
  } else if("reopen".equals(action)) {
   owner(r,uid);if("DISCUSSION".equals(s.getString("phase")))throw bad("当前已在需求讨论阶段");s.put("phase","DISCUSSION");s.put("proposals",new JSONArray());s.put("confirmations",new JSONObject());s.remove("draft");s.remove("summary");
  } else throw bad("操作无效");
  return persist(r,s,uid);
 }
 private Object generate(CollaborationRoom r,JSONObject s,Long uid){
   owner(r,uid);phase(s,"DISCUSSION");if(s.getJSONArray("members").size()<2)throw bad("请至少邀请一位同行人加入");
   JSONArray accepted=new JSONArray(),rejected=new JSONArray();int count=s.getJSONArray("members").size();
   for(Object item:s.getJSONArray("proposals")){JSONObject p=(JSONObject)item;JSONObject votes=p.getJSONObject("votes");if(votes.size()!=count)throw bad("请等待所有成员对每个提议完成投票");long yes=votes.values().stream().filter(Boolean.TRUE::equals).count();if(yes>count/2)accepted.add(p.getString("text"));else rejected.add(p.getString("text"));}
   if(accepted.isEmpty())throw bad("至少需要一个过半数赞成的提议；平票不会通过");
   if("RUNNING".equals(s.getString("aiStatus"))&&System.currentTimeMillis()-s.getLongValue("aiStartedAt")<120000)throw bad("AI 正在调整，请等待当前结果");
   String runId=UUID.randomUUID().toString();JSONObject snapshot=planningSnapshot(s);s.put("aiRunId",runId);s.put("aiStatus","RUNNING");s.put("aiStartedAt",System.currentTimeMillis());s.put("aiMessage","正在结合成员投票调整路线…");persist(r,s,uid);
   try {
   String prompt="请仅对下面已有路线做最小改动。已通过需求="+accepted.toJSONString()+"；未通过需求不得执行="+rejected.toJSONString()+"；已有路线（仅这些站点允许修改）="+s.getJSONArray("plan").toJSONString();
   String reply=ai.adjustRoute(prompt);
   if(reply==null||reply.contains("【演示模式】")||reply.contains("服务暂时不可用"))throw new BusinessException(502,"AI 服务暂不可用，原路线保持不变，请稍后重试");
   JSONObject generated=parsePlan(reply);if(generated==null)throw bad("AI 返回空方案，请重试");
   String summary=clean(generated.getString("summary"),1000);
   if(Boolean.TRUE.equals(generated.getBoolean("needsManualAdjustment")))throw bad("需要手动调整或补充信息："+summary);
   JSONArray changes=generated.getJSONArray("changes");JSONArray draft=JSON.parseArray(s.getJSONArray("plan").toJSONString());
   if(changes==null||changes.size()>draft.size()||generated.containsKey("waypoints"))throw bad("AI 未返回局部修改格式，已拒绝替换原路线");
   Set<String> edited=new HashSet<>();JSONArray appliedChanges=new JSONArray();
   for(Object item:changes){
    if(!(item instanceof JSONObject))throw bad("AI 修改格式无效");JSONObject patch=(JSONObject)item;String id=patch.getString("id");Integer day=patch.getInteger("day");String time=patch.getString("time");
    if(id==null||day==null||time==null||!time.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]"))throw bad("AI 修改缺少有效站点或时间");
    JSONObject target=null;for(Object stop:draft){JSONObject candidate=(JSONObject)stop;if(id.equals(candidate.getString("id"))&&day==candidate.getIntValue("day"))target=candidate;}
    if(target==null)throw bad("AI 试图新增地点或改变天数，已拦截；请使用手动调整");
    if(!edited.add(day+":"+id))throw bad("AI 重复修改同一站点，已拦截");
    String note=clean(patch.getString("note"),500),reason=clean(patch.getString("reason"),500);
    if(!time.equals(target.getString("time"))||!note.equals(target.getString("note")))appliedChanges.add(obj("id",id,"day",day,"name",target.getString("name"),"beforeTime",target.getString("time"),"afterTime",time,"reason",reason));
    target.put("time",time);target.put("note",note);
   }
   int previousDay=0,previousTime=-1;
   for(Object item:draft){JSONObject stop=(JSONObject)item;int day=stop.getIntValue("day");String time=stop.getString("time");int minutes=Integer.parseInt(time.substring(0,2))*60+Integer.parseInt(time.substring(3));if(day==previousDay&&minutes<=previousTime)throw bad("局部调整导致站点时间冲突，原路线未变；请补充要求或手动调整");previousDay=day;previousTime=minutes;}
   for(int attempt=0;attempt<5;attempt++){
    CollaborationRoom fresh=room(r.getId());JSONObject current=state(fresh);
    if(!runId.equals(current.getString("aiRunId"))||!snapshot.equals(planningSnapshot(current)))throw new BusinessException(409,"需求或路线已变化，请根据最新投票重新生成");
    current.put("summarySource","ai");current.put("adjustmentChanges",appliedChanges);current.put("draft",draft);current.put("summary",clean(generated.getString("summary"),1000));current.put("accepted",accepted);current.put("phase","PREVIEW");current.put("confirmations",new JSONObject());current.put("aiStatus","READY");current.put("aiMessage","调整草案已生成，请查看变化并发布");
    try{return persist(fresh,current,uid);}catch(BusinessException e){if(e.getCode()!=409||attempt==4)throw e;}
   }
   throw bad("房间更新频繁，请重试");
   } catch(RuntimeException error){failGeneration(r.getId(),runId,uid,error instanceof BusinessException?error.getMessage():"AI 调整失败，请重试");throw error;}

 }
 private JSONObject planningSnapshot(JSONObject s){return obj("plan",s.getJSONArray("plan"),"proposals",s.getJSONArray("proposals"),"members",s.getJSONArray("members"),"phase",s.getString("phase"));}
 private void failGeneration(String id,String runId,Long uid,String message){for(int i=0;i<3;i++){CollaborationRoom r=room(id);JSONObject s=state(r);if(!runId.equals(s.getString("aiRunId")))return;s.put("aiStatus","ERROR");s.put("aiMessage",message);try{persist(r,s,uid);return;}catch(BusinessException e){if(e.getCode()!=409)return;}}}
 private List<MapPlace> catalog() { return places.selectList(null).stream().filter(p->Arrays.asList("scenic","commercial","restaurant","transport").contains(p.getCategory())&&p.getLatitude()!=null&&p.getLongitude()!=null).collect(Collectors.toList()); }
 private JSONObject waypoint(MapPlace p,int day,String time,String note) { return obj("id",p.getId().toString(),"name",p.getName(),"day",day,"time",time,"note",note,"latitude",p.getLatitude(),"longitude",p.getLongitude(),"image",p.getCover(),"address",p.getAddress(),"scenicId","scenic".equals(p.getCategory())?p.getSourceId():null); }
 private JSONObject parsePlan(String reply) { try { Matcher m=Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```",Pattern.CASE_INSENSITIVE).matcher(reply);return JSON.parseObject(m.find()?m.group(1):reply); } catch(Exception e) { throw bad("AI 返回内容无法解析，原方案未修改，请重试"); } }
}
