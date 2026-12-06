package com.guilin.tourism.service;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import javax.annotation.PreDestroy;
import java.util.concurrent.*;
import java.util.*;
/** Single-instance event delivery. Clients refetch authorized state after each invalidation. */
@Service public class CollaborationEvents {
 private final ConcurrentMap<String,CopyOnWriteArraySet<SseEmitter>> clients=new ConcurrentHashMap<>();
 private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"collaboration-heartbeat");t.setDaemon(true);return t;});
 public CollaborationEvents(){clock.scheduleAtFixedRate(()->clients.keySet().forEach(id->send(id,"heartbeat")),15,15,TimeUnit.SECONDS);}
 public SseEmitter subscribe(String room){CopyOnWriteArraySet<SseEmitter> set=clients.computeIfAbsent(room,k->new CopyOnWriteArraySet<>());if(set.size()>=36)throw new com.guilin.tourism.exception.BusinessException(429,"房间连接过多，请关闭多余标签页");SseEmitter emitter=new SseEmitter(60000L);set.add(emitter);Runnable remove=()->{set.remove(emitter);};emitter.onCompletion(remove);emitter.onTimeout(()->{remove.run();emitter.complete();});emitter.onError(e->remove.run());try{emitter.send(SseEmitter.event().name("ready").data("connected"));}catch(Exception e){remove.run();emitter.complete();}return emitter;}
 public void changed(String room){send(room,"changed");}
 private void send(String room,String event){Set<SseEmitter> set=clients.get(room);if(set==null)return;for(SseEmitter emitter:set){try{emitter.send(SseEmitter.event().name(event).data("refresh"));}catch(Exception e){set.remove(emitter);emitter.complete();}}}
 @PreDestroy public void close(){clock.shutdownNow();clients.values().forEach(set->set.forEach(SseEmitter::complete));clients.clear();}
}
