package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.dto.ChangePasswordDTO;
import com.travel.dto.LoginDTO;
import com.travel.dto.PreferenceDTO;
import com.travel.dto.RegisterDTO;
import com.travel.dto.UpdateProfileDTO;
import com.travel.entity.Admin;
import com.travel.entity.User;
import com.travel.entity.UserPreference;
import com.travel.mapper.AdminMapper;
import com.travel.mapper.UserMapper;
import com.travel.mapper.UserPreferenceMapper;
import com.travel.security.JwtUtil;
import com.travel.security.UserContext;
import com.travel.service.SystemConfigService;
import com.travel.service.UserService;
import com.travel.vo.LoginVO;
import com.travel.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户/认证 Service 实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final AdminMapper adminMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final JwtUtil jwtUtil;
    private final SystemConfigService systemConfigService;

    @Override
    public LoginVO login(LoginDTO dto) {
        if ("admin".equals(dto.getUserType())) {
            return adminLogin(dto);
        }
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || !BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
        return buildLoginVO(user.getUserId(), user.getUsername(), "user");
    }

    private LoginVO adminLogin(LoginDTO dto) {
        Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, dto.getUsername()));
        if (admin == null || !BCrypt.checkpw(dto.getPassword(), admin.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        // 记录最后登录时间
        Admin update = new Admin();
        update.setAdminId(admin.getAdminId());
        update.setLastLoginTime(java.time.LocalDateTime.now());
        adminMapper.updateById(update);
        return buildLoginVO(admin.getAdminId(), admin.getUsername(), admin.getRole());
    }

    private LoginVO buildLoginVO(Integer userId, String username, String role) {
        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.createToken(userId, username, role));
        vo.setUserId(userId);
        vo.setUsername(username);
        vo.setRole(role);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        if (!systemConfigService.getBoolValue("register_enabled", true)) {
            throw new BusinessException("平台已关闭注册，请联系管理员");
        }
        Long count = count(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在，请更换");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        save(user);

        // 注册即采集偏好：作为推荐画像初值（选填字段为空则用默认值）
        UserPreference preference = new UserPreference();
        preference.setUserId(user.getUserId());
        preference.setPreferredType(StrUtil.blankToDefault(dto.getPreferredType(), null));
        preference.setBudgetLevel(dto.getBudgetLevel() == null ? 2
                : Math.max(1, Math.min(3, dto.getBudgetLevel())));
        preference.setTravelStyle(StrUtil.blankToDefault(dto.getTravelStyle(), null));
        preferenceMapper.insert(preference);
    }

    @Override
    public UserVO currentUser() {
        User user = getById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return UserVO.from(user);
    }

    @Override
    public void updateProfile(UpdateProfileDTO dto) {
        User user = new User();
        user.setUserId(UserContext.getUserId());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setGender(dto.getGender());
        user.setAvatar(dto.getAvatar());
        updateById(user);
    }

    @Override
    public void changePassword(ChangePasswordDTO dto) {
        User user = getById(UserContext.getUserId());
        if (user == null || !BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        User update = new User();
        update.setUserId(user.getUserId());
        update.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        updateById(update);
    }

    @Override
    public UserPreference getPreference() {
        Integer userId = UserContext.getUserId();
        UserPreference preference = preferenceMapper.selectOne(
                new LambdaQueryWrapper<UserPreference>().eq(UserPreference::getUserId, userId));
        if (preference == null) {
            preference = new UserPreference();
            preference.setUserId(userId);
            preference.setBudgetLevel(2);
            preferenceMapper.insert(preference);
        }
        return preference;
    }

    @Override
    public void savePreference(PreferenceDTO dto) {
        UserPreference preference = getPreference();
        preference.setPreferredType(dto.getPreferredType());
        preference.setBudgetLevel(dto.getBudgetLevel());
        preference.setTravelStyle(dto.getTravelStyle());
        preference.setPreferredSeason(dto.getPreferredSeason());
        preferenceMapper.updateById(preference);
    }
}
