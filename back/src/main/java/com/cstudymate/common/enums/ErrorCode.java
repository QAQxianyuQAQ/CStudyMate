package com.cstudymate.common.enums;

import lombok.Getter;

@Getter
public enum ErrorCode {

    SUCCESS(0, "success"),
    BAD_REQUEST(40000, "请求参数不合法"),
    UNAUTHORIZED(40100, "登录状态已过期，请重新登录"),
    FORBIDDEN(40300, "当前账号无权访问该资源"),
    NOT_FOUND(40400, "请求资源不存在"),
    LOGIN_FAILED(40101, "用户名或密码错误"),
    ACCOUNT_DISABLED(40301, "账号已被禁用"),
    BIZ_ERROR(50000, "业务处理失败"),
    SYSTEM_ERROR(50001, "系统繁忙，请稍后重试");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
