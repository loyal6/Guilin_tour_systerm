package com.guilin.tourism.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.guilin.tourism.entity.AiChat;
import com.guilin.tourism.mapper.AiChatMapper;
import com.guilin.tourism.service.DeepSeekService;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class DeepSeekServiceImpl implements DeepSeekService {

    @Value("${api.deepseek.key}")
    private String apiKey;

    @Value("${api.deepseek.base-url}")
    private String baseUrl;

    @Value("${api.deepseek.model}")
    private String model;

    @Resource
    private AiChatMapper aiChatMapper;

    private static final String SYSTEM_PROMPT =
            "你是桂林旅游智能规划助手，专注于桂林旅游资源规划。" +
                    "你了解桂林所有主要景点（象鼻山、漓江、阳朔、龙脊梯田、叠彩山等）的详细信息。" +
                    "规划必须形成了解、路线、可选预订、日程的可执行闭环。" +
                    "可使用的典型住宿包括桂林漓江大瀑布饭店、桂林榕湖饭店、阳朔西街悦舍酒店、遇龙河悦榕庄、龙脊梯田景区民宿。" +
                    "可使用的交通枢纽包括桂林站、桂林北站、桂林两江国际机场。" +
                    "可见回复只保留150字以内的路线概览与关键提醒，不要展示JSON。" +
                    "回复末尾必须使用markdown代码块返回标准JSON对象，字段为title和waypoints。" +
                    "waypoints字段：name、day、note、placeType；placeType只能为scenic或hotel。" +
                    "多日行程应在每天游览结束后推荐地理位置合理的酒店，最后一天无需强制住宿；酒店预订是可选项。" +
                    "不要编造实时班次、实时路况或不存在的地点。请用中文回答。";

    @Override
    public String chat(String sessionId, Long userId, String userMessage) {
        saveChat(sessionId, userId, "user", userMessage);
        List<Map<String, String>> messages = buildMessages(sessionId, userMessage);
        String reply = callDeepSeek(messages);
        saveChat(sessionId, userId, "assistant", reply);
        return reply;
    }

    @Override
    public String planRoute(String requirement) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(msg("system", SYSTEM_PROMPT));
        messages.add(msg("user", "请为我规划路线：" + requirement + "\n请在回复末尾附上JSON格式的waypoints。"));
        return callDeepSeek(messages);
    }

    private String callDeepSeek(List<Map<String, String>> messages) {
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(baseUrl + "/chat/completions");
            post.setConfig(RequestConfig.custom().setConnectTimeout(10000).setConnectionRequestTimeout(10000).setSocketTimeout(45000).build());
            post.setHeader("Authorization", "Bearer " + apiKey);
            post.setHeader("Content-Type", "application/json");
            JSONObject body = new JSONObject();
            body.put("model", model);
            body.put("messages", messages);
            body.put("temperature", 0.7);
            body.put("max_tokens", 2000);
            post.setEntity(new StringEntity(body.toJSONString(), StandardCharsets.UTF_8));
            CloseableHttpResponse resp = client.execute(post);
            String respBody = EntityUtils.toString(resp.getEntity(), StandardCharsets.UTF_8);
            JSONObject json = JSON.parseObject(respBody);
            JSONArray choices = json.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                return choices.getJSONObject(0).getJSONObject("message").getString("content");
            }
            return "抱歉，AI规划服务暂时不可用，请稍后重试。";
        } catch (Exception e) {
            return "【演示模式】AI服务暂时不可用，已为你生成基础路线。\n\n**第一天**：象鼻山→两江四湖夜游\n**第二天**：漓江阳朔段→阳朔西街\n**第三天**：龙脊梯田\n\n```json\n{\"waypoints\":[{\"name\":\"象鼻山\",\"longitude\":110.296565,\"latitude\":25.267571,\"day\":1,\"note\":\"早上游览\"},{\"name\":\"漓江阳朔段\",\"longitude\":110.500359,\"latitude\":24.772084,\"day\":2,\"note\":\"乘船游览\"},{\"name\":\"龙脊梯田\",\"longitude\":110.012500,\"latitude\":25.741944,\"day\":3,\"note\":\"全天游览\"}]}\n```";
        }
    }

    private List<Map<String, String>> buildMessages(String sessionId, String currentMsg) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(msg("system", SYSTEM_PROMPT));
        List<AiChat> history = aiChatMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiChat>()
                        .eq(AiChat::getSessionId, sessionId)
                        .orderByAsc(AiChat::getCreateTime)
                        .last("LIMIT 10")
        );
        for (AiChat h : history) messages.add(msg(h.getRole(), h.getContent()));
        messages.add(msg("user", currentMsg));
        return messages;
    }

    private void saveChat(String sessionId, Long userId, String role, String content) {
        AiChat chat = new AiChat();
        chat.setSessionId(sessionId); chat.setUserId(userId);
        chat.setRole(role); chat.setContent(content);
        aiChatMapper.insert(chat);
    }

    private Map<String, String> msg(String role, String content) {
        Map<String, String> m = new HashMap<>();
        m.put("role", role); m.put("content", content); return m;
    }
}
