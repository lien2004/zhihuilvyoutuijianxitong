package com.travel.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.dto.ChangePasswordDTO;
import com.travel.dto.LoginDTO;
import com.travel.dto.PreferenceDTO;
import com.travel.dto.RegisterDTO;
import com.travel.dto.UpdateProfileDTO;
import com.travel.entity.User;
import com.travel.entity.UserPreference;
import com.travel.vo.LoginVO;
import com.travel.vo.UserVO;

/**
 * 用户/认证 Service
 */
public interface UserService extends IService<User> {

    /** 登录（用户端与管理端共用） */
    LoginVO login(LoginDTO dto);

    /** 注册，并初始化默认偏好记录 */
    void register(RegisterDTO dto);

    /** 当前登录用户个人信息 */
    UserVO currentUser();

    /** 修改个人信息 */
    void updateProfile(UpdateProfileDTO dto);

    /** 修改密码 */
    void changePassword(ChangePasswordDTO dto);

    /** 查询偏好（不存在则初始化默认记录） */
    UserPreference getPreference();

    /** 保存偏好 */
    void savePreference(PreferenceDTO dto);
}
