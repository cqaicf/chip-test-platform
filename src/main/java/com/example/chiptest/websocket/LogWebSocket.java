package com.example.chiptest.websocket;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 考点6：WebSocket + 线程池实时日志推送。
 *
 * <p>网页端连接后下发远程指令，服务端用独立线程读取脚本/子进程的输出流，
 * 每读一行即通过 {@code session.getBasicRemote().sendText()} 流式推送给前端。
 * 用线程池避免大量连接时频繁创建/销毁线程。
 *
 * <p>{@code @ServerEndpoint} 实例由容器为每个连接创建（非 Spring 单例），
 * 故这里用静态线程池在所有连接间共享。
 */
@Component
@ServerEndpoint("/ws/log/{sessionId}")
public class LogWebSocket {

    private static final Logger log = LoggerFactory.getLogger(LogWebSocket.class);

    private static final ExecutorService LOG_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "ws-log-streamer");
        t.setDaemon(true);
        return t;
    });

    /** 在线连接数，便于观测。 */
    private static final AtomicInteger ONLINE = new AtomicInteger();
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();

    private Future<?> streamingTask;

    @OnOpen
    public void onOpen(Session session, @PathParam("sessionId") String sessionId) {
        SESSIONS.put(session.getId(), session);
        log.info("ws log opened, sessionId={}, online={}", sessionId, ONLINE.incrementAndGet());
        streamingTask = LOG_EXECUTOR.submit(() -> streamLogs(session, sessionId));
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        // 网页端下发指令（演示：回显）
        sendQuietly(session, "ack: " + message);
    }

    @OnClose
    public void onClose(Session session) {
        SESSIONS.remove(session.getId());
        if (streamingTask != null) {
            streamingTask.cancel(true);
        }
        log.info("ws log closed, online={}", ONLINE.decrementAndGet());
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.warn("ws log error: {}", error.getMessage());
    }

    /** 模拟读取远程脚本输出流并逐行推送。 */
    private void streamLogs(Session session, String sessionId) {
        try {
            sendQuietly(session, "[" + sessionId + "] remote command started");
            for (int i = 1; i <= 5 && session.isOpen() && !Thread.currentThread().isInterrupted(); i++) {
                sendQuietly(session, String.format("[%s] step %d/5 running...", sessionId, i));
                Thread.sleep(200);
            }
            sendQuietly(session, "[" + sessionId + "] remote command finished, exit=0");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void sendQuietly(Session session, String text) {
        try {
            if (session.isOpen()) {
                synchronized (session) {
                    session.getBasicRemote().sendText(text);
                }
            }
        } catch (IOException e) {
            log.warn("failed to push log: {}", e.getMessage());
        }
    }

    public static int onlineCount() {
        return ONLINE.get();
    }
}
