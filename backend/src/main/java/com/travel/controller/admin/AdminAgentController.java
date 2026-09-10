package com.travel.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.OpLog;
import com.travel.common.Result;
import com.travel.entity.AgentConfig;
import com.travel.service.AgentConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端：AI 智能体配置管理（多协议供应商 + 模型参数）
 */
@RestController
@RequestMapping("/api/admin/agents")
@RequiredArgsConstructor
public class AdminAgentController {

    private final AgentConfigService agentConfigService;

    /** 智能体配置分页 */
    @GetMapping("/page")
    public Result<IPage<AgentConfig>> page(@RequestParam(defaultValue = "1") Integer page,
                                           @RequestParam(defaultValue = "10") Integer size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(agentConfigService.pageQuery(page, size, keyword, status));
    }

    /** 新增 / 修改智能体配置 */
    @PostMapping
    @OpLog(module = "智能体配置", action = "保存")
    public Result<AgentConfig> save(@RequestBody AgentConfig config) {
        return Result.ok(agentConfigService.saveAgent(config));
    }

    /** 启用 / 停用 */
    @PutMapping("/{id}/status/{status}")
    @OpLog(module = "智能体配置", action = "变更状态")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        agentConfigService.changeStatus(id, status);
        return Result.ok();
    }

    /** 设为默认智能体（AI 助手按此配置调用） */
    @PutMapping("/{id}/default")
    @OpLog(module = "智能体配置", action = "设为默认")
    public Result<Void> setDefault(@PathVariable Integer id) {
        agentConfigService.setDefault(id);
        return Result.ok();
    }

    /** 删除智能体配置 */
    @DeleteMapping("/{id}")
    @OpLog(module = "智能体配置", action = "删除")
    public Result<Void> remove(@PathVariable Integer id) {
        agentConfigService.removeAgent(id);
        return Result.ok();
    }

    /** 连通性测试（按协议探测对应服务端点） */
    @PostMapping("/{id}/test")
    @OpLog(module = "智能体配置", action = "连通性测试")
    public Result<Map<String, Object>> test(@PathVariable Integer id) {
        return Result.ok(agentConfigService.testConnection(id));
    }
}
