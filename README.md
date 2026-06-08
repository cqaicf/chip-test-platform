# 芯片测试中台与研发效能数据平台（核心考点示例工程）

把简历项目里的 **7 个核心考点**抽取为可独立运行 / 测试的最小实现。
使用 **H2 内存库** 与 **内嵌 Redis**，无需任何外部依赖即可启动与测试。

技术栈：Spring Boot 3.2 · Spring Data JPA · Spring Data Redis · WebSocket · OkHttp · Apache POI · JUnit 5。

## 快速开始

```bash
mvn spring-boot:run        # 启动后访问 http://localhost:8080 打开 Demo 页
mvn test                   # 运行全部考点的单元/集成测试
mvn package                # 构建可执行 jar
```

启动后浏览器打开 <http://localhost:8080>，页面上每个卡片对应一个考点，点击即可触发。

## 考点与代码对照

| 考点 | 能力 | 关键类 |
| --- | --- | --- |
| 1 | 限量凭证发放：Redis 原子计数器 + Lua 脚本 + 机器指纹，防超发/一机一证 | `license/LicenseService` + `resources/lua/issue_license.lua` |
| 2 | CompletableFuture 并行采集多仓库统计 | `codestats/CodeStatsService#collectAllRepoStats` |
| 3 | Redis 缓存策略：互斥锁防击穿 + 定时主动刷新 | `codestats/CodeStatsService#getModuleCodeRank/refreshCache` |
| 4 | 异步下载 + 固定线程池控并发 + OkHttp 重试拦截器 | `download/AttachmentDownloader` + `download/RetryInterceptor` |
| 5 | 长时测试结果异步回收：幂等表(唯一键) + 状态机 | `testresult/TestResultService` + `IdempotencyGuard` |
| 6 | WebSocket + 线程池实时日志流式推送 | `websocket/LogWebSocket` |
| 7 | 多线程并行生成 Excel 报表 + 邮件汇总 | `report/ReportService` |

线程池统一在 `config/ThreadPoolConfig` 显式构造（采集/下载/报表各一个）。

## HTTP 接口速查

```
POST /api/license/issue?machineId=xxx     # 领取凭证
GET  /api/license/remaining               # 当日剩余配额
POST /api/code-stats/collect   (body: ["repoUrl", ...])
GET  /api/code-stats/module-rank
POST /api/test/start?taskId=xxx&machineId=xxx
POST /api/test/callback        (body: {taskId, machineId, data})
POST /api/download/attachments (body: ["fileUrl", ...])
POST /api/report/generate
WS   /ws/log/{sessionId}                   # 实时日志通道
```

## 对接真实中间件

示例默认用 H2 + 内嵌 Redis。生产环境对接时：

- **Redis**：设 `embedded.redis.enabled=false`，配置 `spring.data.redis.host/port` 指向真实 Redis。
- **数据库**：把 `spring.datasource` 换成 MySQL 驱动与连接串（实体/SQL 兼容 MySQL 模式）。
- **配置中心**：`@Value`/`application.yml` 等价于项目中的 Nacos 动态配置。
- **调度**：`@Scheduled` 等价于项目中的 XXL-JOB 触发。
- **邮件**：配置 `spring.mail.*`；无 SMTP 时发送失败仅记录日志、不阻塞主流程。
