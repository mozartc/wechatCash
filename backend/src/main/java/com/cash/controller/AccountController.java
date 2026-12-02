package com.cash.controller;

import com.cash.dto.AccountDtos;
import com.cash.dto.AccountDtos.AccountVo;
import com.cash.dto.AccountDtos.RecordVo;
import com.cash.dto.Result;
import com.cash.exception.UnauthorizedException;
import com.cash.interceptor.AuthInterceptor;
import com.cash.model.User;
import com.cash.service.CashService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final CashService cashService;

    public AccountController(CashService cashService) {
        this.cashService = cashService;
    }

    /** 账户列表（带最新余额） */
    @GetMapping
    public Result<List<AccountVo>> list() {
        return Result.ok(cashService.listAccounts(currentUser().getId()));
    }

    /** 新建账户 */
    @PostMapping
    public Result<AccountVo> create(@Valid @RequestBody AccountDtos.CreateRequest req) {
        return Result.ok(cashService.createAccount(currentUser().getId(), req));
    }

    /** 账户详情 */
    @GetMapping("/{id}")
    public Result<AccountVo> detail(@PathVariable String id) {
        return Result.ok(cashService.getVo(currentUser().getId(), id));
    }

    /** 编辑账户 */
    @PutMapping("/{id}")
    public Result<AccountVo> update(@PathVariable String id,
                                    @Valid @RequestBody AccountDtos.UpdateRequest req) {
        return Result.ok(cashService.updateAccount(currentUser().getId(), id, req));
    }

    /** 删除账户（连同余额记录） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable String id) {
        cashService.deleteAccount(currentUser().getId(), id);
        return Result.ok();
    }

    /** 余额记录列表（时间倒序，带涨跌） */
    @GetMapping("/{id}/records")
    public Result<List<RecordVo>> records(@PathVariable String id) {
        return Result.ok(cashService.listRecords(currentUser().getId(), id));
    }

    /** 录入余额（同一天已存在则覆盖） */
    @PostMapping("/{id}/records")
    public Result<RecordVo> addRecord(@PathVariable String id,
                                      @Valid @RequestBody AccountDtos.RecordSaveRequest req) {
        return Result.ok(cashService.addRecord(currentUser().getId(), id, req));
    }

    private User currentUser() {
        User user = AuthInterceptor.currentUser();
        if (user == null) {
            throw new UnauthorizedException("请先登录");
        }
        return user;
    }
}
