package com.cash.controller;

import com.cash.dto.AccountDtos.SummaryVo;
import com.cash.dto.Result;
import com.cash.exception.UnauthorizedException;
import com.cash.interceptor.AuthInterceptor;
import com.cash.model.User;
import com.cash.service.CashService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SummaryController {

    private final CashService cashService;

    public SummaryController(CashService cashService) {
        this.cashService = cashService;
    }

    /** 总资产 / 分类汇总 / 近 30 天趋势 */
    @GetMapping("/summary")
    public Result<SummaryVo> summary() {
        User user = AuthInterceptor.currentUser();
        if (user == null) {
            throw new UnauthorizedException("请先登录");
        }
        return Result.ok(cashService.summary(user.getId()));
    }
}
