package com.medichannel.api.websocket;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class MedichannelWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MedichannelWebSocketHandler.class);

    private final WsSessionRegistry registry;
    private final RealtimePusher pusher;
    private final JsonMapper jsonMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(WsSessionRegistry.ATTR_USER_ID);
        String role = (String) session.getAttributes().get(WsSessionRegistry.ATTR_ROLE);
        if (userId == null) {
            try {
                session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Unauthenticated"));
            } catch (Exception ignored) {
                // ignore
            }
            return;
        }
        registry.register(userId, session);
        pusher.sendToSession(session, WsMessageType.CONNECTED, Map.of(
                "userId", userId,
                "role", role == null ? "" : role
        ));
        log.debug("WS connected userId={} sessionId={}", userId, session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String type;
        try {
            JsonNode root = jsonMapper.readTree(message.getPayload());
            JsonNode typeNode = root.get("type");
            type = typeNode == null || typeNode.isNull() ? null : typeNode.asString();
        } catch (Exception ex) {
            pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                    "code", "INVALID_ENVELOPE",
                    "message", "Expected JSON { type, payload }"
            ));
            return;
        }

        if (type == null || type.isBlank()) {
            pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                    "code", "MISSING_TYPE",
                    "message", "Envelope type is required"
            ));
            return;
        }

        if (WsMessageType.PING.equals(type)) {
            pusher.sendToSession(session, WsMessageType.PONG, Map.of("ts", Instant.now().toString()));
            return;
        }

        pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                "code", "UNKNOWN_TYPE",
                "message", "Unsupported message type: " + type
        ));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.unregister(session);
        log.debug("WS closed sessionId={} status={}", session.getId(), status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        registry.unregister(session);
        log.debug("WS transport error sessionId={}", session.getId(), exception);
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.SERVER_ERROR);
            }
        } catch (Exception ignored) {
            // ignore
        }
    }
}
