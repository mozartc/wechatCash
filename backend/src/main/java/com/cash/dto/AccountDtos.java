package com.cash.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class AccountDtos {

    /** 新建账户 */
    public record CreateRequest(
            @NotBlank(message = "账户名称不能为空") @Size(max = 30, message = "账户名称过长") String name,
            @NotBlank(message = "账户类型不能为空") String type,
            @Size(max = 30, message = "机构名称过长") String institution,
            @Size(max = 100, message = "备注过长") String remark,
            BigDecimal initBalance,   // 期初余额（可空 = 暂不录入）
            LocalDate initDate        // 期初日期（可空，默认当天）
    ) {
    }

    /** 编辑账户 */
    public record UpdateRequest(
            @NotBlank(message = "账户名称不能为空") @Size(max = 30, message = "账户名称过长") String name,
            @NotBlank(message = "账户类型不能为空") String type,
            @Size(max = 30, message = "机构名称过长") String institution,
            @Size(max = 100, message = "备注过长") String remark,
            @Min(value = 0, message = "账户状态只能为 0 或 1")
            @Max(value = 1, message = "账户状态只能为 0 或 1") Integer status
    ) {
    }

    /** 新增 / 修改余额记录 */
    public record RecordSaveRequest(
            @NotNull(message = "余额不能为空") BigDecimal balance,
            LocalDate recordDate,     // 可空 = 当天
            @Size(max = 100, message = "备注过长") String remark
    ) {
    }

    /** 账户视图（带最新余额） */
    public record AccountVo(
            String id,
            String name,
            String type,
            String institution,
            String remark,
            int status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            BigDecimal latestBalance,     // 最新余额（无记录为 null）
            LocalDate latestBalanceDate,  // 最新余额日期
            BigDecimal prevBalance,       // 最新余额减去上一条余额（沿用既有 JSON 字段名）
            int recordCount
    ) {
    }

    /** 余额记录视图 */
    public record RecordVo(
            String id,
            String accountId,
            BigDecimal balance,
            LocalDate recordDate,
            String remark,
            LocalDateTime createdAt,
            BigDecimal change              // 相对上一条的涨跌（首条为 null）
    ) {
    }

    /** 汇总 */
    public record SummaryVo(
            BigDecimal totalBalance,          // 总资产（启用账户的最新余额合计）
            int activeAccounts,               // 启用账户数
            int archivedAccounts,             // 归档账户数
            List<TypeSummary> byType,         // 按类型汇总
            List<TrendPoint> trend            // 近 30 天总资产趋势
    ) {
    }

    public record TypeSummary(
            String type,
            BigDecimal amount,
            int count
    ) {
    }

    public record TrendPoint(
            LocalDate date,
            BigDecimal total
    ) {
    }
}
