package com.cash.model;

import java.time.LocalDateTime;

/** 用户（微信登录后自动创建） */
public class User {
    private String id;
    private String openid;          // 微信 openid
    private String nickname;        // 昵称（可空）
    private String token;           // 登录令牌
    private LocalDateTime tokenExpireAt;
    private LocalDateTime createdAt;

    public User() {
    }

    public User(String id, String openid, String nickname, String token,
                LocalDateTime tokenExpireAt, LocalDateTime createdAt) {
        this.id = id;
        this.openid = openid;
        this.nickname = nickname;
        this.token = token;
        this.tokenExpireAt = tokenExpireAt;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOpenid() { return openid; }
    public void setOpenid(String openid) { this.openid = openid; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public LocalDateTime getTokenExpireAt() { return tokenExpireAt; }
    public void setTokenExpireAt(LocalDateTime tokenExpireAt) { this.tokenExpireAt = tokenExpireAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
