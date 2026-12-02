package com.cash.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    /** 登录请求：前端 wx.login 拿到的 code */
    public record LoginRequest(
            @NotBlank(message = "code 不能为空") String code
    ) {
    }

    /** 登录响应 */
    public record LoginResponse(
            String token,
            String userId,
            String nickname
    ) {
    }
}
