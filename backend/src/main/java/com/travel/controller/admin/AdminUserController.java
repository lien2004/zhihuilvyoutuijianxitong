package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.User;
import com.travel.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端：用户管理
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private static final String DEFAULT_PASSWORD = "123456";

    private final UserService userService;

    @GetMapping("/page")
    public Result<IPage<User>> page(@RequestParam(defaultValue = "1") Integer page,
                                    @RequestParam(defaultValue = "10") Integer size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) Integer status) {
        IPage<User> result = userService.page(new Page<>(page, size),
                new LambdaQueryWrapper<User>()
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(User::getUsername, keyword)
                                .or().like(User::getEmail, keyword)
                                .or().like(User::getPhone, keyword))
                        .eq(status != null, User::getStatus, status)
                        .orderByDesc(User::getUserId));
        // 不返回密码字段
        result.getRecords().forEach(u -> u.setPassword(null));
        return Result.ok(result);
    }

    /** 启用 / 禁用 */
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        User user = new User();
        user.setUserId(id);
        user.setStatus(status);
        userService.updateById(user);
        return Result.ok();
    }

    /** 重置密码为 123456 */
    @PutMapping("/{id}/password/reset")
    public Result<Void> resetPassword(@PathVariable Integer id) {
        User user = new User();
        user.setUserId(id);
        user.setPassword(BCrypt.hashpw(DEFAULT_PASSWORD));
        userService.updateById(user);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        userService.removeById(id);
        return Result.ok();
    }
}
