package com.travel.agent.tool;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 本次对话的工具调用记录器：AgentService 每轮对话开始前清空，
 * 工具执行时记录，对话结束后随 agent_task 审计落库。
 */
@Component
public class ToolCallRecorder {

    private final ThreadLocal<List<String>> CALLS = ThreadLocal.withInitial(ArrayList::new);

    public void record(String toolName) {
        CALLS.get().add(toolName);
    }

    /** 取走本次记录（取后清空） */
    public List<String> drain() {
        List<String> calls = CALLS.get();
        List<String> copy = new ArrayList<>(calls);
        calls.clear();
        return copy;
    }
}
