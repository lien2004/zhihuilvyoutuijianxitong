package com.travel.agent;

import com.travel.agent.core.AgentService;
import com.travel.agent.llm.LlmClient;
import com.travel.common.Result;
import com.travel.dto.ChatDTO;
import com.travel.entity.ChatMessage;
import com.travel.entity.ChatSession;
import com.travel.security.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 智能体接口（需登录）
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final LlmClient llmClient;

    /** 与旅游助手对话（返回会话ID + 回复 + 本次使用的工具） */
    @PostMapping("/chat")
    public Result<AgentService.ChatResult> chat(@RequestBody @Valid ChatDTO dto) {
        return Result.ok(agentService.chat(UserContext.getUserId(), dto.getSessionId(), dto.getMessage()));
    }

    /** 我的会话列表 */
    @GetMapping("/sessions")
    public Result<List<ChatSession>> sessions() {
        return Result.ok(agentService.mySessions(UserContext.getUserId()));
    }

    /** 某会话的历史消息 */
    @GetMapping("/sessions/{id}/messages")
    public Result<List<ChatMessage>> messages(@PathVariable Integer id) {
        return Result.ok(agentService.messages(UserContext.getUserId(), id));
    }

    /** 删除会话 */
    @DeleteMapping("/sessions/{id}")
    public Result<Void> deleteSession(@PathVariable Integer id) {
        agentService.deleteSession(UserContext.getUserId(), id);
        return Result.ok();
    }

    /** Agent 运行状态（前端显示"大模型已连接/离线"用） */
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        return Result.ok(Map.of(
                "llmAvailable", llmClient.available(),
                "mode", "llm"));
    }
}
