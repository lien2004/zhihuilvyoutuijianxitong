package com.travel.agent.llm.impl;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.travel.agent.AgentProperties;
import com.travel.agent.llm.LlmClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * OpenAI 兼容网关客户端（API Key 方式接入）
 * 请求：POST {api-url}/chat/completions，Header: Authorization: Bearer {apiKey}
 * 响应：choices[0].message.content + usage token 统计
 * 大模型生成较慢，读超时设置为 120 秒
 */
@Slf4j
public class OpenAiCompatibleLlmClient implements LlmClient {

    private final AgentProperties properties;
    private final RestClient restClient;

    public OpenAiCompatibleLlmClient(AgentProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(120_000);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages) {
        JSONObject body = new JSONObject();
        body.set("model", properties.getModel());
        body.set("messages", messages.stream()
                .map(m -> new JSONObject().set("role", m.role()).set("content", m.content()))
                .toList());
        body.set("temperature", properties.getTemperature());
        body.set("max_tokens", properties.getMaxTokens());
        body.set("stream", false);

        try {
            String resp = restClient.post()
                    .uri(properties.getApiUrl() + "/chat/completions")
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            String content = json.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getStr("content", "");
            JSONObject usage = json.getJSONObject("usage");
            return new LlmResponse(
                    content,
                    usage == null ? 0 : usage.getInt("prompt_tokens", 0),
                    usage == null ? 0 : usage.getInt("completion_tokens", 0));
        } catch (Exception e) {
            log.error("调用 LLM 网关失败：{}", e.getMessage());
            throw new RuntimeException("调用大模型服务失败：" + e.getMessage(), e);
        }
    }

    @Override
    public boolean available() {
        try {
            String resp = restClient.get()
                    .uri(properties.getApiUrl() + "/models")
                    .retrieve()
                    .body(String.class);
            JSONArray models = JSONUtil.parseObj(resp).getJSONArray("data");
            return models != null && !models.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
