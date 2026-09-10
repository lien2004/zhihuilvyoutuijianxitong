package com.travel.controller;

import com.travel.common.OpLog;
import com.travel.common.Result;
import com.travel.dto.LoginDTO;
import com.travel.dto.RegisterDTO;
import com.travel.service.UserService;
import com.travel.vo.LoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录 / 注册（免登录访问）
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /** 登录（userType：user 普通用户 / admin 管理员） */
    @PostMapping("/login")
    @OpLog(module = "认证管理", action = "登录")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    /** 用户注册 */
    @PostMapping("/register")
    @OpLog(module = "认证管理", action = "注册")
    public Result<Void> register(@RequestBody @Valid RegisterDTO dto) {
        userService.register(dto);
        return Result.ok();
    }
}
