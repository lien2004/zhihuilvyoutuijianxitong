package com.travel.controller;

import com.travel.common.Result;
import com.travel.dto.ChangePasswordDTO;
import com.travel.dto.PreferenceDTO;
import com.travel.dto.UpdateProfileDTO;
import com.travel.entity.UserPreference;
import com.travel.service.UserService;
import com.travel.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户个人中心接口（需登录）
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 个人信息 */
    @GetMapping("/info")
    public Result<UserVO> info() {
        return Result.ok(userService.currentUser());
    }

    /** 修改个人信息 */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody UpdateProfileDTO dto) {
        userService.updateProfile(dto);
        return Result.ok();
    }

    /** 修改密码 */
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordDTO dto) {
        userService.changePassword(dto);
        return Result.ok();
    }

    /** 查询旅游偏好 */
    @GetMapping("/preference")
    public Result<UserPreference> getPreference() {
        return Result.ok(userService.getPreference());
    }

    /** 保存旅游偏好 */
    @PutMapping("/preference")
    public Result<Void> savePreference(@RequestBody PreferenceDTO dto) {
        userService.savePreference(dto);
        return Result.ok();
    }
}
