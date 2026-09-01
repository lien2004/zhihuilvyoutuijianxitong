package com.travel.agent.llm.impl;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.travel.agent.AgentProperties;
import com.travel.agent.llm.LlmClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Ollama 本地模型客户端（可选方案：离线/零费用演示用）
 * 切换方式：application.yml 中 travel.agent.provider 改为 ollama
 */
@Slf4j
public class OllamaLlmClient implements LlmClient {

    private final AgentProperties properties;
    private final RestClient restClient;

    public OllamaLlmClient(AgentProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(120_000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages) {
        JSONObject body = new JSONObject();
        body.set("model", properties.getModel());
        body.set("stream", false);
        body.set("messages", messages.stream()
                .map(m -> new JSONObject().set("role", m.role()).set("content", m.content()))
                .toList());
        JSONObject options = new JSONObject();
        options.set("temperature", properties.getTemperature());
        options.set("num_predict", properties.getMaxTokens());
        body.set("options", options);

        try {
            String resp = restClient.post()
                    .uri(properties.getApiUrl() + "/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            String content = json.getJSONObject("message").getStr("content", "");
            // Ollama 的 token 统计字段与 OpenAI 不同
            int input = json.getInt("prompt_eval_count", 0);
            int output = json.getInt("eval_count", 0);
            return new LlmResponse(content, input, output);
        } catch (Exception e) {
            log.error("调用 Ollama 失败：{}", e.getMessage());
            throw new RuntimeException("调用大模型服务失败，请确认 Ollama 已启动（" + properties.getApiUrl() + "）", e);
        }
    }

    @Override
    public boolean available() {
        try {
            String resp = restClient.get()
                    .uri(properties.getApiUrl() + "/api/tags")
                    .retrieve()
                    .body(String.class);
            JSONArray models = JSONUtil.parseObj(resp).getJSONArray("models");
            return models != null && !models.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
