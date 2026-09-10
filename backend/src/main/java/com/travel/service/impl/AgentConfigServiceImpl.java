package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.entity.AgentConfig;
import com.travel.event.AgentConfigChangedEvent;
import com.travel.mapper.AgentConfigMapper;
import com.travel.service.AgentConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI 智能体配置 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentConfigServiceImpl extends ServiceImpl<AgentConfigMapper, AgentConfig> implements AgentConfigService {

    private final ApplicationEventPublisher eventPublisher;

    /** 支持的接入协议 */
    private static final Set<String> PROTOCOLS = Set.of("openai", "ollama", "anthropic");

    /** 默认智能体缓存（配置变更时失效，DB 异常时兜底为 null） */
    private final AtomicReference<AgentConfig> defaultCache = new AtomicReference<>();

    @Override
    public IPage<AgentConfig> pageQuery(Integer page, Integer size, String keyword, Integer status) {
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size),
                new LambdaQueryWrapper<AgentConfig>()
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(AgentConfig::getName, keyword)
                                .or().like(AgentConfig::getAgentKey, keyword)
                                .or().like(AgentConfig::getModel, keyword))
                        .eq(status != null, AgentConfig::getStatus, status)
                        .orderByDesc(AgentConfig::getIsDefault)
                        .orderByDesc(AgentConfig::getConfigId));
    }

    @Override
    public AgentConfig saveAgent(AgentConfig config) {
        if (StrUtil.isBlank(config.getName()) || StrUtil.isBlank(config.getAgentKey())) {
            throw new BusinessException("智能体标识与名称不能为空");
        }
        if (!PROTOCOLS.contains(config.getProtocol())) {
            throw new BusinessException("不支持的协议：" + config.getProtocol() + "（可选 openai/ollama/anthropic）");
        }
        config.setAgentKey(config.getAgentKey().trim());

        Long dup = count(new LambdaQueryWrapper<AgentConfig>()
                .eq(AgentConfig::getAgentKey, config.getAgentKey())
                .ne(config.getConfigId() != null, AgentConfig::getConfigId, config.getConfigId()));
        if (dup != null && dup > 0) {
            throw new BusinessException("智能体标识已存在：" + config.getAgentKey());
        }

        if (config.getConfigId() != null) {
            // 更新：apiKey 留空则保留原值，避免明文回显后被清空
            if (StrUtil.isBlank(config.getApiKey())) {
                AgentConfig old = getById(config.getConfigId());
                if (old == null) {
                    throw new BusinessException("配置不存在");
                }
                config.setApiKey(old.getApiKey());
                if (StrUtil.isBlank(config.getSystemPrompt())) {
                    config.setSystemPrompt(old.getSystemPrompt());
                }
            }
            updateById(config);
        } else {
            if (config.getStatus() == null) {
                config.setStatus(1);
            }
            if (config.getIsDefault() == null) {
                config.setIsDefault(0);
            }
            save(config);
        }

        // 设为默认时清除其他默认标记
        if (Integer.valueOf(1).equals(config.getIsDefault())) {
            update(new LambdaUpdateWrapper<AgentConfig>()
                    .ne(AgentConfig::getConfigId, config.getConfigId())
                    .set(AgentConfig::getIsDefault, 0));
        } else if (count() == 1) {
            // 全表唯一一条时自动成为默认
            update(new LambdaUpdateWrapper<AgentConfig>()
                    .eq(AgentConfig::getConfigId, config.getConfigId())
                    .set(AgentConfig::getIsDefault, 1));
        }
        refreshCache();
        return getById(config.getConfigId());
    }

    @Override
    public void changeStatus(Integer configId, Integer status) {
        AgentConfig config = getById(configId);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        if (Integer.valueOf(1).equals(config.getIsDefault()) && Integer.valueOf(0).equals(status)) {
            throw new BusinessException("不能停用默认智能体，请先将其他配置设为默认");
        }
        update(new LambdaUpdateWrapper<AgentConfig>()
                .eq(AgentConfig::getConfigId, configId)
                .set(AgentConfig::getStatus, status));
        refreshCache();
    }

    @Override
    public void setDefault(Integer configId) {
        AgentConfig config = getById(configId);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        if (Integer.valueOf(0).equals(config.getStatus())) {
            throw new BusinessException("停用状态的智能体不能设为默认");
        }
        update(new LambdaUpdateWrapper<AgentConfig>().set(AgentConfig::getIsDefault, 0));
        update(new LambdaUpdateWrapper<AgentConfig>()
                .eq(AgentConfig::getConfigId, configId)
                .set(AgentConfig::getIsDefault, 1)
                .set(AgentConfig::getStatus, 1));
        refreshCache();
    }

    @Override
    public void removeAgent(Integer configId) {
        AgentConfig config = getById(configId);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        removeById(configId);
        // 删除的是默认配置时，自动提升最早的一条启用配置
        if (Integer.valueOf(1).equals(config.getIsDefault())) {
            AgentConfig next = list(new LambdaQueryWrapper<AgentConfig>()
                            .eq(AgentConfig::getStatus, 1)
                            .orderByAsc(AgentConfig::getConfigId))
                    .stream().findFirst().orElse(null);
            if (next != null) {
                update(new LambdaUpdateWrapper<AgentConfig>()
                        .eq(AgentConfig::getConfigId, next.getConfigId())
                        .set(AgentConfig::getIsDefault, 1));
            }
        }
        refreshCache();
    }

    @Override
    public AgentConfig getDefaultAgent() {
        AgentConfig cached = defaultCache.get();
        if (cached != null) {
            return cached;
        }
        try {
            AgentConfig def = getOne(new LambdaQueryWrapper<AgentConfig>()
                    .eq(AgentConfig::getIsDefault, 1)
                    .eq(AgentConfig::getStatus, 1)
                    .last("LIMIT 1"));
            if (def == null) {
                // 没有显式默认时取最早启用的配置
                def = list(new LambdaQueryWrapper<AgentConfig>()
                                .eq(AgentConfig::getStatus, 1)
                                .orderByAsc(AgentConfig::getConfigId))
                        .stream().findFirst().orElse(null);
            }
            defaultCache.set(def);
            return def;
        } catch (Exception e) {
            log.warn("读取默认智能体配置失败，回退 yml 兜底配置: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public Map<String, Object> snapshot() {
        AgentConfig def = getDefaultAgent();
        if (def == null) {
            return Map.of("framework", "spring-ai", "source", "yml-fallback");
        }
        return Map.of(
                "framework", "spring-ai",
                "agent", def.getName(),
                "agentKey", def.getAgentKey(),
                "protocol", def.getProtocol(),
                "model", StrUtil.nullToEmpty(def.getModel()));
    }

    @Override
    public Map<String, Object> testConnection(Integer configId) {
        AgentConfig config = getById(configId);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        return testConnection(config);
    }

    @Override
    public Map<String, Object> testConnection(AgentConfig config) {
        long start = System.currentTimeMillis();
        try {
            RestClient client = buildProbeClient();
            String url;
            RestClient.RequestHeadersSpec<?> spec;
            switch (StrUtil.nullToEmpty(config.getProtocol())) {
                case "ollama" -> {
                    url = StrUtil.nullToEmpty(config.getBaseUrl()) + "/api/tags";
                    spec = client.get().uri(url);
                }
                case "anthropic" -> {
                    url = StrUtil.nullToEmpty(config.getBaseUrl()) + "/v1/models";
                    spec = client.get().uri(url)
                            .header("x-api-key", StrUtil.nullToEmpty(config.getApiKey()))
                            .header("anthropic-version", "2023-06-01");
                }
                default -> {
                    url = StrUtil.nullToEmpty(config.getBaseUrl()) + "/v1/models";
                    spec = client.get().uri(url)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + StrUtil.nullToEmpty(config.getApiKey()));
                }
            }
            String resp = spec.retrieve().body(String.class);
            boolean ok = resp != null && (resp.contains("\"data\"") || resp.contains("\"models\""));
            long cost = System.currentTimeMillis() - start;
            if (ok) {
                return Map.of("success", true, "message", "连接成功（" + cost + "ms）", "costMs", cost);
            }
            return Map.of("success", false, "message", "服务可达但响应异常，请检查地址/密钥", "costMs", cost);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - start;
            log.warn("智能体连通性测试失败 id={}: {}", config.getConfigId(), e.getMessage());
            return Map.of("success", false, "message", "连接失败：" + StrUtil.maxLength(e.getMessage(), 120), "costMs", cost);
        }
    }

    /** 配置变更：失效缓存并广播事件（动态 ChatClient 工厂重建） */
    private void refreshCache() {
        defaultCache.set(null);
        eventPublisher.publishEvent(new AgentConfigChangedEvent(this));
    }

    private RestClient buildProbeClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
