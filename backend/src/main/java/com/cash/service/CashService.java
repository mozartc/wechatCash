package com.cash.service;

import com.cash.dto.AccountDtos.AccountVo;
import com.cash.dto.AccountDtos.CreateRequest;
import com.cash.dto.AccountDtos.RecordSaveRequest;
import com.cash.dto.AccountDtos.RecordVo;
import com.cash.dto.AccountDtos.SummaryVo;
import com.cash.dto.AccountDtos.TrendPoint;
import com.cash.dto.AccountDtos.TypeSummary;
import com.cash.dto.AccountDtos.UpdateRequest;
import com.cash.exception.BizException;
import com.cash.model.Account;
import com.cash.model.BalanceRecord;
import com.cash.store.DataStore;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 账户 / 余额记录 / 汇总核心业务。
 */
@Service
public class CashService {

    private static final List<String> TYPES =
            List.of("bank", "alipay", "wechat", "fund", "stock", "other");
    private static final Comparator<BalanceRecord> BY_DATE_DESC =
            Comparator.comparing(BalanceRecord::getRecordDate).reversed()
                    .thenComparing(Comparator.comparing(BalanceRecord::getCreatedAt).reversed());

    private final DataStore store;

    public CashService(DataStore store) {
        this.store = store;
    }

    // ================= 账户 =================

    public AccountVo createAccount(String userId, CreateRequest req) {
        checkType(req.type());
        Account a = new Account(
                newId(), userId, req.name().trim(), req.type(),
                trimOrNull(req.institution()), trimOrNull(req.remark()),
                1, LocalDateTime.now(), LocalDateTime.now());
        synchronized (this) {
            List<Account> list = new ArrayList<>(store.getAccounts());
            list.add(a);
            store.saveAccounts(list);
            // 期初余额
            if (req.initBalance() != null) {
                addRecordInternal(userId, a.getId(), req.initBalance(),
                        req.initDate() == null ? LocalDate.now() : req.initDate(), "期初余额");
            }
        }
        return getVo(userId, a.getId());
    }

    public AccountVo updateAccount(String userId, String accountId, UpdateRequest req) {
        checkType(req.type());
        Account a = own(userId, accountId);
        synchronized (this) {
            List<Account> list = new ArrayList<>(store.getAccounts());
            Account upd = new Account(a.getId(), a.getUserId(), req.name().trim(), req.type(),
                    trimOrNull(req.institution()), trimOrNull(req.remark()),
                    req.status() == null ? a.getStatus() : req.status(),
                    a.getCreatedAt(), LocalDateTime.now());
            list.removeIf(x -> x.getId().equals(accountId));
            list.add(upd);
            store.saveAccounts(list);
        }
        return getVo(userId, accountId);
    }

    /** 删除账户（连同其余额记录） */
    public void deleteAccount(String userId, String accountId) {
        own(userId, accountId);
        synchronized (this) {
            List<Account> accounts = new ArrayList<>(store.getAccounts());
            accounts.removeIf(x -> x.getId().equals(accountId));
            store.saveAccounts(accounts);
            List<BalanceRecord> records = new ArrayList<>(store.getRecords());
            records.removeIf(r -> r.getAccountId().equals(accountId));
            store.saveRecords(records);
        }
    }

    /** 账户列表：启用在前、按更新时间倒序 */
    public List<AccountVo> listAccounts(String userId) {
        return store.getAccounts().stream()
                .filter(a -> a.getUserId().equals(userId))
                .sorted(Comparator.comparingInt(Account::getStatus).reversed()
                        .thenComparing(Comparator.comparing(Account::getUpdatedAt).reversed()))
                .map(a -> toVo(a, recordsOf(a.getId())))
                .collect(Collectors.toList());
    }

    public AccountVo getVo(String userId, String accountId) {
        Account a = own(userId, accountId);
        return toVo(a, recordsOf(accountId));
    }

    // ================= 余额记录 =================

    public RecordVo addRecord(String userId, String accountId, RecordSaveRequest req) {
        RecordVo vo;
        synchronized (this) {
            own(userId, accountId);
            vo = addRecordInternal(userId, accountId, req.balance(),
                    req.recordDate() == null ? LocalDate.now() : req.recordDate(),
                    trimOrNull(req.remark()));
        }
        return vo;
    }

    /** 同一天已有记录则覆盖更新，否则新增 */
    private RecordVo addRecordInternal(String userId, String accountId, BigDecimal balance,
                                       LocalDate date, String remark) {
        List<BalanceRecord> list = new ArrayList<>(store.getRecords());
        BalanceRecord exist = list.stream()
                .filter(r -> r.getAccountId().equals(accountId) && r.getRecordDate().equals(date))
                .findFirst().orElse(null);
        BalanceRecord saved;
        if (exist != null) {
            saved = new BalanceRecord(exist.getId(), exist.getUserId(), exist.getAccountId(),
                    balance, date, remark, exist.getCreatedAt());
            list.removeIf(r -> r.getId().equals(exist.getId()));
        } else {
            saved = new BalanceRecord(newId(), userId, accountId, balance, date, remark,
                    LocalDateTime.now());
        }
        list.add(saved);
        store.saveRecords(list);
        return toRecordVo(saved, recordsOf(accountId));
    }

    public void deleteRecord(String userId, String recordId) {
        BalanceRecord r = store.getRecords().stream()
                .filter(x -> x.getId().equals(recordId) && x.getUserId().equals(userId))
                .findFirst().orElseThrow(() -> new BizException("记录不存在"));
        synchronized (this) {
            List<BalanceRecord> list = new ArrayList<>(store.getRecords());
            list.removeIf(x -> x.getId().equals(recordId));
            store.saveRecords(list);
        }
    }

    /** 账户的余额记录（时间倒序，带涨跌） */
    public List<RecordVo> listRecords(String userId, String accountId) {
        own(userId, accountId);
        List<BalanceRecord> sorted = recordsOf(accountId).stream()
                .sorted(BY_DATE_DESC)
                .collect(Collectors.toList());
        List<RecordVo> vos = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            vos.add(new RecordVo(
                    sorted.get(i).getId(), sorted.get(i).getAccountId(),
                    sorted.get(i).getBalance(), sorted.get(i).getRecordDate(),
                    sorted.get(i).getRemark(), sorted.get(i).getCreatedAt(),
                    i + 1 < sorted.size()
                            ? sorted.get(i).getBalance().subtract(sorted.get(i + 1).getBalance())
                            : null));
        }
        return vos;
    }

    // ================= 汇总 =================

    public SummaryVo summary(String userId) {
        List<Account> mine = store.getAccounts().stream()
                .filter(a -> a.getUserId().equals(userId))
                .collect(Collectors.toList());
        List<Account> active = mine.stream().filter(a -> a.getStatus() == 1)
                .collect(Collectors.toList());

        // 每账户最新余额
        Map<String, BalanceRecord> latest = latestByAccount();
        BigDecimal total = active.stream()
                .map(a -> latest.get(a.getId()) == null ? BigDecimal.ZERO : latest.get(a.getId()).getBalance())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 类型汇总（固定顺序）
        List<TypeSummary> byType = new ArrayList<>();
        for (String type : TYPES) {
            List<Account> group = active.stream().filter(a -> a.getType().equals(type))
                    .collect(Collectors.toList());
            if (group.isEmpty()) continue;
            BigDecimal amount = group.stream()
                    .map(a -> latest.get(a.getId()) == null ? BigDecimal.ZERO : latest.get(a.getId()).getBalance())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            byType.add(new TypeSummary(type, amount, group.size()));
        }

        // 近 30 天趋势：每天的"当日有效最新余额"合计
        List<TrendPoint> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int d = 29; d >= 0; d--) {
            LocalDate day = today.minusDays(d);
            BigDecimal dayTotal = BigDecimal.ZERO;
            for (Account a : active) {
                BalanceRecord r = latestOnOrBefore(a.getId(), day, latest.get(a.getId()));
                if (r != null) {
                    dayTotal = dayTotal.add(r.getBalance());
                }
            }
            trend.add(new TrendPoint(day, dayTotal));
        }

        return new SummaryVo(total, active.size(),
                (int) mine.stream().filter(a -> a.getStatus() == 0).count(), byType, trend);
    }

    // ================= 内部工具 =================

    private void checkType(String type) {
        if (!TYPES.contains(type)) {
            throw new BizException("账户类型不合法，可选：" + String.join("/", TYPES));
        }
    }

    private Account own(String userId, String accountId) {
        return store.getAccounts().stream()
                .filter(a -> a.getId().equals(accountId) && a.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new BizException("账户不存在"));
    }

    private List<BalanceRecord> recordsOf(String accountId) {
        return store.getRecords().stream()
                .filter(r -> r.getAccountId().equals(accountId))
                .collect(Collectors.toList());
    }

    /** accountId -> 最新一条记录 */
    private Map<String, BalanceRecord> latestByAccount() {
        Map<String, BalanceRecord> map = new LinkedHashMap<>();
        store.getRecords().stream()
                .sorted(Comparator.comparing(BalanceRecord::getRecordDate)
                        .thenComparing(BalanceRecord::getCreatedAt))
                .forEach(r -> map.put(r.getAccountId(), r));
        return map;
    }

    /** day 当天或之前最新一条记录（无则 null） */
    private BalanceRecord latestOnOrBefore(String accountId, LocalDate day, BalanceRecord latest) {
        if (latest == null || latest.getRecordDate().isAfter(day)) {
            return store.getRecords().stream()
                    .filter(r -> r.getAccountId().equals(accountId) && !r.getRecordDate().isAfter(day))
                    .max(Comparator.comparing(BalanceRecord::getRecordDate)
                            .thenComparing(BalanceRecord::getCreatedAt))
                    .orElse(null);
        }
        return latest;
    }

    private AccountVo toVo(Account a, List<BalanceRecord> records) {
        List<BalanceRecord> sorted = records.stream().sorted(BY_DATE_DESC)
                .collect(Collectors.toList());
        BalanceRecord latest = sorted.isEmpty() ? null : sorted.get(0);
        BalanceRecord prev = sorted.size() > 1 ? sorted.get(1) : null;
        return new AccountVo(a.getId(), a.getName(), a.getType(), a.getInstitution(),
                a.getRemark(), a.getStatus(), a.getCreatedAt(), a.getUpdatedAt(),
                latest == null ? null : latest.getBalance(),
                latest == null ? null : latest.getRecordDate(),
                latest == null || prev == null ? null
                        : latest.getBalance().subtract(prev.getBalance()),
                sorted.size());
    }

    private RecordVo toRecordVo(BalanceRecord r, List<BalanceRecord> records) {
        List<BalanceRecord> sorted = records.stream().sorted(BY_DATE_DESC)
                .collect(Collectors.toList());
        int idx = -1;
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).getId().equals(r.getId())) { idx = i; break; }
        }
        return new RecordVo(r.getId(), r.getAccountId(), r.getBalance(), r.getRecordDate(),
                r.getRemark(), r.getCreatedAt(),
                idx >= 0 && idx + 1 < sorted.size()
                        ? r.getBalance().subtract(sorted.get(idx + 1).getBalance())
                        : null);
    }

    private String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String trimOrNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
