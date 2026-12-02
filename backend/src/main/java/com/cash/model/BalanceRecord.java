package com.cash.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 余额记录：某账户某天的余额快照 */
public class BalanceRecord {
    private String id;
    private String userId;
    private String accountId;
    private BigDecimal balance;      // 当日余额
    private LocalDate recordDate;   // 记录日期
    private String remark;          // 备注
    private LocalDateTime createdAt;

    public BalanceRecord() {
    }

    public BalanceRecord(String id, String userId, String accountId, BigDecimal balance,
                         LocalDate recordDate, String remark, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.accountId = accountId;
        this.balance = balance;
        this.recordDate = recordDate;
        this.remark = remark;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
