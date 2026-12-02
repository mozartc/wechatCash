package com.cash.controller;

import com.cash.dto.AccountDtos.RecordVo;
import com.cash.dto.Result;
import com.cash.exception.UnauthorizedException;
import com.cash.interceptor.AuthInterceptor;
import com.cash.model.User;
import com.cash.service.CashService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/records")
public class RecordController {

    private final CashService cashService;

    public RecordController(CashService cashService) {
        this.cashService = cashService;
    }

    /** 删除一条余额记录 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable String id) {
        User user = AuthInterceptor.currentUser();
        if (user == null) {
            throw new UnauthorizedException("请先登录");
        }
        cashService.deleteRecord(user.getId(), id);
        return Result.ok();
    }
}
