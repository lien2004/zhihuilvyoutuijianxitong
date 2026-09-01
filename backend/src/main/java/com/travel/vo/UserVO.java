package com.travel.vo;

import com.travel.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户个人信息视图
 */
@Data
public class UserVO {

    private Integer userId;

    private String username;

    private String email;

    private String phone;

    private String avatar;

    /** 性别：0女 1男 2保密 */
    private Integer gender;

    private LocalDateTime createTime;

    public static UserVO from(User user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        vo.setUserId(user.getUserId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
