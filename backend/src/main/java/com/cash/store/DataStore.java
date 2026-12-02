package com.cash.store;

import com.cash.model.Account;
import com.cash.model.BalanceRecord;
import com.cash.model.User;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV 文件存储：users.csv / accounts.csv / records.csv
 * 启动时全量加载到内存，写操作全量落盘；个人记账规模下性能完全够用。
 */
@Component
public class DataStore {

    private static final Logger log = LoggerFactory.getLogger(DataStore.class);

    private final Path usersFile;
    private final Path accountsFile;
    private final Path recordsFile;

    /** 线程可见的内存数据 */
    private volatile List<User> users = new ArrayList<>();
    private volatile List<Account> accounts = new ArrayList<>();
    private volatile List<BalanceRecord> records = new ArrayList<>();

    public DataStore(@Value("${cash.data-dir}") String dataDir) {
        Path dir = Path.of(dataDir);
        this.usersFile = dir.resolve("users.csv");
        this.accountsFile = dir.resolve("accounts.csv");
        this.recordsFile = dir.resolve("records.csv");
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(usersFile.getParent());
        users = readUsers();
        accounts = readAccounts();
        records = readRecords();
        log.info("CSV 数据加载完成：users={}, accounts={}, records={}", users.size(), accounts.size(), records.size());
    }

    // ---------------- 内存数据访问 ----------------

    public List<User> getUsers() { return users; }

    public List<Account> getAccounts() { return accounts; }

    public List<BalanceRecord> getRecords() { return records; }

    public synchronized void saveUsers(List<User> data) {
        users = new ArrayList<>(data);
        writeUsers(data);
    }

    public synchronized void saveAccounts(List<Account> data) {
        accounts = new ArrayList<>(data);
        writeAccounts(data);
    }

    public synchronized void saveRecords(List<BalanceRecord> data) {
        records = new ArrayList<>(data);
        writeRecords(data);
    }

    // ---------------- users.csv ----------------

    private List<User> readUsers() throws IOException {
        List<User> list = new ArrayList<>();
        if (!Files.exists(usersFile)) {
            return list;
        }
        try (CSVParser parser = CSVParser.parse(usersFile.toFile(), StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build())) {
            for (CSVRecord r : parser) {
                User u = new User();
                u.setId(r.get(0));
                u.setOpenid(r.get(1));
                u.setNickname(nullable(r.get(2)));
                u.setToken(nullable(r.get(3)));
                u.setTokenExpireAt(nullable(r.get(4)) == null ? null : LocalDateTime.parse(r.get(4)));
                u.setCreatedAt(LocalDateTime.parse(r.get(5)));
                list.add(u);
            }
        }
        return list;
    }

    private void writeUsers(List<User> data) {
        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(Files.newOutputStream(usersFile), StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.builder().setHeader("id", "openid", "nickname", "token",
                        "token_expire_at", "created_at").build())) {
            for (User u : data) {
                printer.printRecord(u.getId(), u.getOpenid(), nv(u.getNickname()), nv(u.getToken()),
                        nv(u.getTokenExpireAt()), nv(u.getCreatedAt()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("写入 users.csv 失败", e);
        }
    }

    // ---------------- accounts.csv ----------------

    private List<Account> readAccounts() throws IOException {
        List<Account> list = new ArrayList<>();
        if (!Files.exists(accountsFile)) {
            return list;
        }
        try (CSVParser parser = CSVParser.parse(accountsFile.toFile(), StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build())) {
            for (CSVRecord r : parser) {
                Account a = new Account();
                a.setId(r.get(0));
                a.setUserId(r.get(1));
                a.setName(r.get(2));
                a.setType(r.get(3));
                a.setInstitution(nullable(r.get(4)));
                a.setRemark(nullable(r.get(5)));
                a.setStatus(Integer.parseInt(r.get(6)));
                a.setCreatedAt(LocalDateTime.parse(r.get(7)));
                a.setUpdatedAt(LocalDateTime.parse(r.get(8)));
                list.add(a);
            }
        }
        return list;
    }

    private void writeAccounts(List<Account> data) {
        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(Files.newOutputStream(accountsFile), StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.builder().setHeader("id", "user_id", "name", "type", "institution",
                        "remark", "status", "created_at", "updated_at").build())) {
            for (Account a : data) {
                printer.printRecord(a.getId(), a.getUserId(), a.getName(), a.getType(),
                        nv(a.getInstitution()), nv(a.getRemark()), a.getStatus(),
                        nv(a.getCreatedAt()), nv(a.getUpdatedAt()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("写入 accounts.csv 失败", e);
        }
    }

    // ---------------- records.csv ----------------

    private List<BalanceRecord> readRecords() throws IOException {
        List<BalanceRecord> list = new ArrayList<>();
        if (!Files.exists(recordsFile)) {
            return list;
        }
        try (CSVParser parser = CSVParser.parse(recordsFile.toFile(), StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build())) {
            for (CSVRecord r : parser) {
                BalanceRecord b = new BalanceRecord();
                b.setId(r.get(0));
                b.setUserId(r.get(1));
                b.setAccountId(r.get(2));
                b.setBalance(new BigDecimal(r.get(3)));
                b.setRecordDate(LocalDate.parse(r.get(4)));
                b.setRemark(nullable(r.get(5)));
                b.setCreatedAt(LocalDateTime.parse(r.get(6)));
                list.add(b);
            }
        }
        return list;
    }

    private void writeRecords(List<BalanceRecord> data) {
        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(Files.newOutputStream(recordsFile), StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.builder().setHeader("id", "user_id", "account_id", "balance",
                        "record_date", "remark", "created_at").build())) {
            for (BalanceRecord b : data) {
                printer.printRecord(b.getId(), b.getUserId(), b.getAccountId(),
                        b.getBalance().toPlainString(), b.getRecordDate(), nv(b.getRemark()),
                        nv(b.getCreatedAt()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("写入 records.csv 失败", e);
        }
    }

    // ---------------- 工具 ----------------

    /** 空串 -> null */
    private String nullable(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    /** null -> 空串（写 CSV 用） */
    private String nv(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
