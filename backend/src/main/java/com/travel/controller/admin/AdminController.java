package com.travel.controller.admin;

import com.travel.common.BusinessException;
import com.travel.common.Result;
import com.travel.entity.Admin;
import com.travel.security.UserContext;
import com.travel.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端接口（/api/admin/** 仅管理员可访问）
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /** 当前管理员信息 */
    @GetMapping("/info")
    public Result<Admin> info() {
        Admin admin = adminService.getById(UserContext.getUserId());
        if (admin == null) {
            throw new BusinessException(401, "管理员不存在");
        }
        admin.setPassword(null);
        return Result.ok(admin);
    }
}
