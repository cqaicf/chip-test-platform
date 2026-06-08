---
name: testing-chip-test-platform-demo
description: End-to-end test the 7 考点 Demo page of chip-test-platform. Use when verifying UI/API changes to the license, code-stats, test-result callback, websocket log, or report features.
---

# Testing chip-test-platform Demo (7 考点)

Self-contained Spring Boot app: embedded Redis + H2, no external services or secrets needed.

## Run it

```bash
cd /home/ubuntu/repos/chip-test-platform
mvn -q -DskipTests package            # produces target/chip-test-platform-1.0.0.jar
nohup java -jar target/chip-test-platform-1.0.0.jar > /tmp/app.log 2>&1 &
# wait ~10s, then health check:
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/   # expect 200
```

Demo page: `http://localhost:8080` (static/index.html). Each card calls an `/api/*` endpoint and shows JSON + 耗时.

## Unit tests

`mvn test` runs 11 tests across 7 classes (all should pass). Tests use `@SpringBootTest(webEnvironment = RANDOM_PORT)` — MOCK env fails because `ServerEndpointExporter` (WebSocket) needs a real servlet container. Keep RANDOM_PORT if adding new @SpringBootTest classes.

## Per-考点 UI checks & pass criteria

- 考点1 限量凭证 (card 1): enter machineId → 【领取凭证】. First time `success:true, remaining:99`. Click again → `success:false, reason:该机器今日已领取凭证`. 【查剩余】 should still show the same remaining (no double decrement).
- 考点2 并行采集 (card 2): 【并行采集10仓库】 returns 10 repos; 耗时 should be ~600ms (serial would be ~3000ms). Pass if << ~1500ms.
- 考点3 看板缓存 (card 2): 【模块代码量排行】 first click ~800ms (DB), second click <~150ms (cache hit), same data.
- 考点5 幂等+状态机 (card 3): 【下发任务】 then 【回调结果】 → `ACCEPTED`; click 【回调结果】 again → `DUPLICATE` (not overwritten).
- 考点6 WebSocket (card 4): 【连接并接收日志】 streams `[connected]` → `step 1/5..5/5 running` → `finished, exit=0` line by line.
- 考点7 并行报表 (card 5): 【生成日报】 returns 3 files `code-volume.xlsx / bug-top3.xlsx / test-result.xlsx`, 耗时 ~900ms.
- 考点4 (异步下载+OkHttp重试+线程池): NOT on the Demo page — only covered by `AttachmentDownloaderTest` / `RetryInterceptorTest`.

## Gotchas

- The Demo uses a CSS grid; when a card's `<pre>` result expands (e.g. the long 并行采集 JSON), cards below reflow and move DOWN. After triggering results in upper cards, re-screenshot before clicking 考点7's button — its y-coordinate shifts. Prefer clicking by the devinid in the returned DOM rather than a remembered pixel coordinate.
- After clicking a button, the result `<pre>` may take 1-2s to populate; if it still shows 等待操作… your click likely missed (card moved) — take a full screenshot and retry.
- Embedded Redis binds port 6390; H2 is in-memory `jdbc:h2:mem:chiptest`. Restarting the app resets all state (license quota back to 100).

## Devin Secrets Needed

None. Fully self-contained.
