package com.cash.exception;

/** 未登录 / 登录态失效 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
