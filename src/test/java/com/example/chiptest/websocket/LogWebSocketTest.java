package com.example.chiptest.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点6：WebSocket 实时日志推送（端到端，真实容器）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LogWebSocketTest {

    @LocalServerPort
    private int port;

    @Test
    void streamsLogLinesToClient() throws Exception {
        List<String> received = new CopyOnWriteArrayList<>();
        CountDownLatch finished = new CountDownLatch(1);

        StandardWebSocketClient client = new StandardWebSocketClient();
        URI uri = URI.create("ws://localhost:" + port + "/ws/log/job-1");

        WebSocketSession session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession s, TextMessage message) {
                received.add(message.getPayload());
                if (message.getPayload().contains("finished")) {
                    finished.countDown();
                }
            }
        }, new WebSocketHttpHeaders(), uri).get(5, TimeUnit.SECONDS);

        boolean done = finished.await(5, TimeUnit.SECONDS);
        session.close(CloseStatus.NORMAL);

        assertThat(done).isTrue();
        assertThat(received).anyMatch(m -> m.contains("started"));
        assertThat(received).anyMatch(m -> m.contains("step"));
        assertThat(received).anyMatch(m -> m.contains("finished"));
    }
}
