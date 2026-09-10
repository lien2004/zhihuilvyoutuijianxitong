package com.travel.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.dto.AdminProfileDTO;
import com.travel.dto.ChangePasswordDTO;
import com.travel.entity.Admin;

/**
 * 管理员 Service：基本信息维护 + 密码修改
 */
public interface AdminService extends IService<Admin> {

    /** 当前管理员信息（脱敏） */
    Admin currentProfile();

    /** 修改个人信息（昵称/邮箱/手机号/头像） */
    void updateProfile(Integer adminId, AdminProfileDTO dto);

    /** 修改密码（校验原密码） */
    void changePassword(Integer adminId, ChangePasswordDTO dto);
}
