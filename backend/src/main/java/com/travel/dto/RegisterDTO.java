package com.travel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册参数
 */
@Data
public class RegisterDTO {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "用户名须为4-20位字母、数字或下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度须为6-32位")
    private String password;

    private String email;

    private String phone;

    /** 偏好旅游类型（逗号分隔的分类名，如：自然风光,历史古迹；选填） */
    private String preferredType;

    /** 消费水平：1低 2中 3高（选填，默认2） */
    private Integer budgetLevel;

    /** 出行方式：自由行/跟团游/自驾游（选填） */
    private String travelStyle;
}
