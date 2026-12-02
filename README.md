# 资产管家 —— 多账户余额管理微信小程序

日常录入多个理财账户、银行账户的余额，自动汇总总资产、按类型统计、展示近 30 天趋势。

- **前端**：Taro 4 + React + TypeScript（编译为微信小程序）
- **后端**：Java 17 + Gradle 8.12.1 + Spring Boot 3.4
- **存储**：本地 CSV 文件（`backend/data/` 下 `users.csv / accounts.csv / records.csv`，无需数据库）
- **登录**：微信登录（wx.login → code2session → token 鉴权）；未配置 AppID 时自动进入**开发模拟模式**

## 目录结构

```
├── backend/                 # Spring Boot 后端
│   ├── build.gradle
│   ├── dependencies.gradle  # 应用与测试依赖
│   └── src/main/
│       ├── java/com/cash/
│       │   ├── controller/  # AuthController / AccountController / RecordController / SummaryController
│       │   ├── service/     # AuthService(微信登录) / CashService(账户+余额+汇总)
│       │   ├── store/       # DataStore：CSV 读写
│       │   ├── interceptor/ # token 鉴权拦截器
│       │   ├── config/     # Web 配置
│       │   ├── dto/ model/ exception/
│       └── resources/application.yml
└── frontend/                # Taro React 小程序
    ├── project.config.json  # 微信开发者工具导入配置
    ├── config/index.ts      # Taro 编译配置
    └── src/
        ├── api/             # 请求封装 + 接口定义
        ├── components/      # LineChart 折线图（Canvas 2d 手绘，零依赖）
        ├── utils/           # 金额/类型格式化
        └── pages/
            ├── index/           # 总览：总资产 + 分类汇总 + 30天趋势 + 账户列表
            ├── account-edit/    # 新增/编辑账户（6 种类型，支持归档/删除）
            ├── account-detail/  # 账户详情：录入余额 + 趋势图 + 记录列表
            └── mine/            # 我的：微信一键登录 + 后端信息
```

## 快速启动

### 1. 启动后端（端口 8080）

```bash
cd backend
gradle bootRun
# 或
gradle build
java -jar build/libs/wechat-cash-backend-0.0.1-SNAPSHOT.jar
```

验证：浏览器访问 http://localhost:8080/api/ping
返回 `{"code":0,...,"data":{"status":"UP","mockMode":true}}` 即成功（`mockMode:true` 表示当前为开发模拟模式）。

### 2. 安装微信开发者工具

官方下载：https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html

### 3. 编译小程序前端

以下命令已使用 Node.js 24 验证。

```bash
cd frontend
npm install --registry=https://registry.npmmirror.com --cache="$USERPROFILE/.npm-cache"
npm run typecheck            # 检查 TypeScript 类型
npm test                     # 运行请求层回归测试
npm run build:weapp          # 产出 dist/ 目录
npm run dev:weapp            # 或开发模式（watch 监听改动）
```

### 4. 微信开发者工具导入

1. 打开微信开发者工具 → 导入项目 → 选择 `frontend/` 目录（**注意是 frontend 根目录，不是 dist**）
2. AppID 选「测试号」（project.config.json 已默认 touristappid）
3. 详情 → 本地设置 → 勾选 **「不校验合法域名…」**（本地后端是 http://localhost:8080）

之后模拟器/真机调试即可看到小程序；真机调试需把 `frontend/src/api/request.ts` 里的
`BASE_URL` 从 `localhost` 改为电脑的局域网 IP。

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/auth/login | 微信登录（code 换 token） |
| GET  | /api/ping | 健康检查（免鉴权） |
| GET  | /api/summary | 总资产/分类汇总/近30天趋势 |
| GET  | /api/accounts | 账户列表（带最新余额、涨跌） |
| POST | /api/accounts | 新建账户（可带期初余额） |
| GET  | /api/accounts/{id} | 账户详情 |
| PUT  | /api/accounts/{id} | 编辑账户（可归档） |
| DELETE | /api/accounts/{id} | 删除账户（连同记录） |
| GET  | /api/accounts/{id}/records | 余额记录列表（倒序带涨跌） |
| POST | /api/accounts/{id}/records | 录入余额（同一天自动覆盖） |
| DELETE | /api/records/{id} | 删除单条记录 |

账户类型：`bank 银行 / alipay 支付宝 / wechat 微信 / fund 基金 / stock 股票 / other 其他`

## 正式启用微信登录

开发模拟模式下所有请求都使用同一个 mock 用户。正式使用：

1. 在 [mp.weixin.qq.com](https://mp.weixin.qq.com) 注册小程序，拿到 **AppID / AppSecret**
2. 填入 `backend/src/main/resources/application.yml`：
   ```yaml
   cash:
     wx:
       appid: "你的AppID"
       secret: "你的AppSecret"
   ```
3. 把 `frontend/project.config.json` 的 `appid` 换成你的 AppID，`src/api/request.ts` 的 `BASE_URL` 换成已备案的 https 域名，并在小程序后台配置服务器域名

## 设计说明

- **余额是快照不是流水**：每天每账户一条记录，重复录入同一天自动覆盖，天然适合"每天看一眼余额"的记账方式
- **涨跌颜色遵循国内习惯**：涨红跌绿
- **总资产趋势**：按"当天或之前最近一条记录"回溯计算，某天没录入也不断线
- **数据即文件**：CSV 明文可读，可直接备份/Excel 打开；数据量在个人使用规模下无性能问题
