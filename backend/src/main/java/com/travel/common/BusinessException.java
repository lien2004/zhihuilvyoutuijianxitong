package com.travel.common;

import lombok.Getter;

/**
 * 业务异常：message 会直接展示给前端用户
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;

    public BusinessException(String message) {
        this(500, message);
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
