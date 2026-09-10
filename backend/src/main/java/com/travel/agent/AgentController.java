package com.travel.agent;

import com.travel.agent.core.AgentService;
import com.travel.common.Result;
import com.travel.dto.ChatDTO;
import com.travel.entity.AgentConfig;
import com.travel.service.AgentConfigService;
import com.travel.vo.ChatMessageVO;
import com.travel.vo.ChatSessionVO;
import com.travel.security.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能体接口（需登录）。接口契约与前端约定保持不变。
 * 模型服务地址/密钥不再取 yml，改为按后台 agent_config 默认智能体动态探测。
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final AgentConfigService agentConfigService;

    /** 与旅游助手对话（返回会话ID + 回复 + 本次使用的工具） */
    @PostMapping("/chat")
    public Result<AgentService.ChatResult> chat(@RequestBody @Valid ChatDTO dto) {
        return Result.ok(agentService.chat(UserContext.getUserId(), dto.getSessionId(), dto.getMessage()));
    }

    /** 我的会话列表 */
    @GetMapping("/sessions")
    public Result<List<ChatSessionVO>> sessions() {
        return Result.ok(agentService.mySessions(UserContext.getUserId()));
    }

    /** 某会话的历史消息 */
    @GetMapping("/sessions/{id}/messages")
    public Result<List<ChatMessageVO>> messages(@PathVariable Integer id) {
        return Result.ok(agentService.messages(UserContext.getUserId(), id));
    }

    /** 删除会话 */
    @DeleteMapping("/sessions/{id}")
    public Result<Void> deleteSession(@PathVariable Integer id) {
        agentService.deleteSession(UserContext.getUserId(), id);
        return Result.ok();
    }

    /**
     * 流式对话（POST + SSE 分帧）：
     *   data: {"type":"delta","content":"..."}  增量文本
     *   data: {"type":"done","sessionId":1,"toolsUsed":[...]}  结束
     *   data: {"type":"error","message":"..."}  失败
     */
    @org.springframework.web.bind.annotation.PostMapping("/chat/stream")
    public void chatStream(@RequestBody @Valid ChatDTO dto, jakarta.servlet.http.HttpServletResponse response)
            throws java.io.IOException {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        java.io.PrintWriter writer = response.getWriter();
        java.util.function.Consumer<String> sink = piece -> {
            try {
                writer.write("data: " + cn.hutool.json.JSONUtil.toJsonStr(
                        java.util.Map.of("type", "delta", "content", piece)) + "\n\n");
                writer.flush();
            } catch (Exception ignored) {
            }
        };
        try {
            AgentService.ChatResult result =
                    agentService.chatStream(UserContext.getUserId(), dto.getSessionId(), dto.getMessage(), sink);
            writer.write("data: " + cn.hutool.json.JSONUtil.toJsonStr(java.util.Map.of(
                    "type", "done",
                    "sessionId", result.sessionId(),
                    "toolsUsed", result.toolsUsed())) + "\n\n");
        } catch (Exception e) {
            writer.write("data: " + cn.hutool.json.JSONUtil.toJsonStr(java.util.Map.of(
                    "type", "error", "message", "AI 服务暂时不可用，请稍后再试")) + "\n\n");
        } finally {
            writer.flush();
        }
    }

    /** Agent 运行状态（前端显示"大模型已连接/离线"及当前智能体/模型名） */
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        AgentConfig agent = agentConfigService.getDefaultAgent();
        Map<String, Object> data = new HashMap<>();
        data.put("mode", "llm");
        if (agent != null) {
            data.put("agent", agent.getName());
            data.put("model", agent.getModel() == null ? "" : agent.getModel());
            data.put("protocol", agent.getProtocol());
            data.put("llmAvailable", Boolean.TRUE.equals(
                    agentConfigService.testConnection(agent).get("success")));
        } else {
            // 未配置智能体：回退 yml 网关配置
            data.put("agent", "默认（yml 配置）");
            data.put("model", "");
            data.put("protocol", "openai");
            data.put("llmAvailable", false);
        }
        return Result.ok(data);
    }
}
