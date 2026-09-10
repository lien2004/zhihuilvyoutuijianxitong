package com.travel.controller.admin;

import com.travel.common.BusinessException;
import com.travel.common.OpLog;
import com.travel.common.Result;
import com.travel.dto.AdminProfileDTO;
import com.travel.dto.ChangePasswordDTO;
import com.travel.entity.Admin;
import com.travel.entity.SystemConfig;
import com.travel.security.UserContext;
import com.travel.service.AdminService;
import com.travel.service.SystemConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理端接口（/api/admin/** 仅管理员可访问）：
 * 管理员个人信息维护 + 系统配置管理
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final SystemConfigService systemConfigService;

    /** 当前管理员信息（脱敏） */
    @GetMapping("/info")
    public Result<Admin> info() {
        Admin admin = adminService.getById(UserContext.getUserId());
        if (admin == null) {
            throw new BusinessException(401, "管理员不存在");
        }
        admin.setPassword(null);
        return Result.ok(admin);
    }

    /** 修改管理员个人信息（昵称/邮箱/手机号/头像） */
    @PutMapping("/info")
    @OpLog(module = "个人信息", action = "修改资料")
    public Result<Void> updateInfo(@RequestBody AdminProfileDTO dto) {
        adminService.updateProfile(UserContext.getUserId(), dto);
        return Result.ok();
    }

    /** 修改管理员密码 */
    @PutMapping("/password")
    @OpLog(module = "个人信息", action = "修改密码")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordDTO dto) {
        adminService.changePassword(UserContext.getUserId(), dto);
        return Result.ok();
    }

    // ==================== 系统配置 ====================

    /** 全量系统配置列表 */
    @GetMapping("/configs")
    public Result<List<SystemConfig>> configs() {
        return Result.ok(systemConfigService.listAll());
    }

    /** 批量更新系统配置（登录过期时间、注册开关等，保存后立即生效） */
    @PutMapping("/configs")
    @OpLog(module = "系统配置", action = "保存")
    public Result<Void> updateConfigs(@RequestBody Map<String, String> configs) {
        systemConfigService.updateBatch(configs);
        return Result.ok();
    }
}
