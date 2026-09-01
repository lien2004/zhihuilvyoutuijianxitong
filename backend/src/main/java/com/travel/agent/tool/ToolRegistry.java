package com.travel.agent.tool;

import com.travel.common.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 工具注册表：Spring 自动收集所有 AgentTool 实现，供 Agent 统一调用
 */
@Component
public class ToolRegistry {

    private final List<AgentTool> tools;

    public ToolRegistry(List<AgentTool> tools) {
        this.tools = tools;
    }

    public List<AgentTool> all() {
        return tools;
    }

    public Object invoke(String name, Map<String, Object> args) {
        return tools.stream()
                .filter(t -> t.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new BusinessException("未注册的工具：" + name))
                .execute(args);
    }
}
