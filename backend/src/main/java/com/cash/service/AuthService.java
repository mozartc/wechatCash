package com.cash.service;

import com.cash.dto.AuthDtos.LoginResponse;
import com.cash.exception.BizException;
import com.cash.model.User;
import com.cash.store.DataStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 微信登录：wx.login 的 code 换 openid，签发 token。
 * 未配置 appid 时进入开发模拟模式（固定 mock 用户，无需真实微信凭证）。
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final long TOKEN_DAYS = 7;
    private static final String MOCK_OPENID = "mock-openid-dev";

    private final DataStore store;
    private final String appid;
    private final String secret;
    private final RestClient restClient = RestClient.create();

    public AuthService(DataStore store,
                       @Value("${cash.wx.appid}") String appid,
                       @Value("${cash.wx.secret}") String secret) {
        this.store = store;
        this.appid = appid == null ? "" : appid.trim();
        this.secret = secret == null ? "" : secret.trim();
    }

    /** 是否开发模拟模式 */
    public boolean isMockMode() {
        return appid.isEmpty() || secret.isEmpty();
    }

    public LoginResponse login(String code) {
        String openid = isMockMode() ? MOCK_OPENID : wechatOpenid(code);
        return issueToken(openid);
    }

    /** 根据 token 找有效用户 */
    public User byToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return store.getUsers().stream()
                .filter(u -> token.equals(u.getToken())
                        && u.getTokenExpireAt() != null
                        && u.getTokenExpireAt().isAfter(LocalDateTime.now()))
                .findFirst()
                .orElse(null);
    }

    public User byId(String userId) {
        return store.getUsers().stream()
                .filter(u -> u.getId().equals(userId))
                .findFirst()
                .orElse(null);
    }

    // ---------------- 内部 ----------------

    /** 调用微信 code2session 换 openid */
    @SuppressWarnings("unchecked")
    private String wechatOpenid(String code) {
        try {
            Map<String, Object> resp = restClient.get()
                    .uri("https://api.weixin.qq.com/sns/jscode2session?appid={a}&secret={s}&js_code={c}&grant_type=authorization_code",
                            appid, secret, code)
                    .retrieve()
                    .body(Map.class);
            if (resp == null || resp.get("openid") == null) {
                Object errcode = resp == null ? null : resp.get("errcode");
                Object errmsg = resp == null ? null : resp.get("errmsg");
                throw new BizException("微信登录失败(" + errcode + ")：" + errmsg);
            }
            return (String) resp.get("openid");
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            // HTTP 异常可能包含请求 URL，其中带有 AppSecret 和临时登录码。
            log.error("调用微信 code2session 失败（{}）", e.getClass().getSimpleName());
            throw new BizException("微信登录服务调用失败，请稍后重试");
        }
    }

    private User findOrCreate(String openid) {
        return store.getUsers().stream()
                .filter(u -> openid.equals(u.getOpenid()))
                .findFirst()
                .orElseGet(() -> new User(
                        UUID.randomUUID().toString().replace("-", ""),
                        openid,
                        "用户" + openid.substring(0, Math.min(6, openid.length())),
                        null, null, LocalDateTime.now()));
    }

    private synchronized LoginResponse issueToken(String openid) {
        User existing = findOrCreate(openid);
        User user = new User(existing.getId(), existing.getOpenid(), existing.getNickname(),
                UUID.randomUUID().toString().replace("-", ""), LocalDateTime.now().plusDays(TOKEN_DAYS),
                existing.getCreatedAt());
        List<User> list = new ArrayList<>(store.getUsers());
        list.removeIf(u -> u.getId().equals(user.getId()));
        list.add(user);
        store.saveUsers(list);
        return new LoginResponse(user.getToken(), user.getId(), user.getNickname());
    }
}
