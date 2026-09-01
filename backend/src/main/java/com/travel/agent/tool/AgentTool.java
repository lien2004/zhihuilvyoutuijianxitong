package com.travel.agent.tool;

import java.util.Map;

/**
 * Agent 工具接口：Agent 可调用的一个"函数"，如景点检索、酒店查询、路线规划
 */
public interface AgentTool {

    /** 工具名（唯一），如 search_attractions */
    String name();

    /** 功能描述（供 LLM 选择工具时参考） */
    String description();

    /** 参数说明（JSON 示例） */
    String parameterHint();

    /**
     * 执行工具
     *
     * @param args 参数
     * @return 执行结果（Map / List 结构，可直接转 JSON 给 LLM 或前端）
     */
    Object execute(Map<String, Object> args);
}
