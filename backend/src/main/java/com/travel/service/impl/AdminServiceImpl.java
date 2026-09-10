package com.travel.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.dto.AdminProfileDTO;
import com.travel.dto.ChangePasswordDTO;
import com.travel.entity.Admin;
import com.travel.mapper.AdminMapper;
import com.travel.service.AdminService;
import org.springframework.stereotype.Service;

/**
 * 管理员 Service 实现
 */
@Service
public class AdminServiceImpl extends ServiceImpl<AdminMapper, Admin> implements AdminService {

    @Override
    public Admin currentProfile() {
        return getById(getCurrentId());
    }

    @Override
    public void updateProfile(Integer adminId, AdminProfileDTO dto) {
        ensureExists(adminId);
        Admin update = new Admin();
        update.setAdminId(adminId);
        update.setNickname(dto.getNickname());
        update.setEmail(dto.getEmail());
        update.setPhone(dto.getPhone());
        update.setAvatar(dto.getAvatar());
        updateById(update);
    }

    @Override
    public void changePassword(Integer adminId, ChangePasswordDTO dto) {
        Admin admin = ensureExists(adminId);
        if (!BCrypt.checkpw(dto.getOldPassword(), admin.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        Admin update = new Admin();
        update.setAdminId(adminId);
        update.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        updateById(update);
    }

    private Admin ensureExists(Integer adminId) {
        Admin admin = getById(adminId);
        if (admin == null) {
            throw new BusinessException(401, "管理员不存在");
        }
        return admin;
    }

    private Integer getCurrentId() {
        return com.travel.security.UserContext.getUserId();
    }
}
