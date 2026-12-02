package com.cash.controller;

import com.cash.dto.Result;
import com.cash.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PingController {

    private final AuthService authService;

    public PingController(AuthService authService) {
        this.authService = authService;
    }

    /** 健康检查 */
    @GetMapping("/ping")
    public Result<Map<String, Object>> ping() {
        return Result.ok(Map.of(
                "status", "UP",
                "mockMode", authService.isMockMode()));
    }
}
