package com.medichannel.api.websocket;

import com.medichannel.api.websocket.dto.AppointmentUpdatePayload;
import com.medichannel.api.websocket.dto.MessagePayload;
import com.medichannel.api.websocket.dto.QueueUpdatePayload;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RealtimePusher {

    private static final Logger log = LoggerFactory.getLogger(RealtimePusher.class);

    private final WsSessionRegistry registry;
    private final JsonMapper jsonMapper;

    public void sendToUser(Long userId, String type, Object payload) {
        sendToSessions(registry.sessionsForUser(userId), type, payload);
    }

    public void sendToSession(WebSocketSession session, String type, Object payload) {
        sendToSessions(Set.of(session), type, payload);
    }

    public void broadcast(String type, Object payload) {
        sendToSessions(registry.allSessions(), type, payload);
    }

    public void broadcastQueueUpdate(QueueUpdatePayload payload) {
        broadcast(WsMessageType.QUEUE_UPDATE, payload);
    }

    public void sendAppointmentUpdate(Long userId, AppointmentUpdatePayload payload) {
        sendToUser(userId, WsMessageType.APPOINTMENT_UPDATE, payload);
    }

    public void sendMessage(Long userId, MessagePayload payload) {
        sendToUser(userId, WsMessageType.MESSAGE, payload);
    }

    private void sendToSessions(Set<WebSocketSession> sessions, String type, Object payload) {
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String json;
        try {
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("type", type);
            envelope.put("payload", payload == null ? Map.of() : payload);
            json = jsonMapper.writeValueAsString(envelope);
        } catch (RuntimeException ex) {
            log.warn("Failed to serialize WS envelope type={}", type, ex);
            return;
        }

        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : sessions) {
            if (session == null || !session.isOpen()) {
                continue;
            }
            try {
                synchronized (session) {
                    if (session.isOpen()) {
                        session.sendMessage(message);
                    }
                }
            } catch (IOException | IllegalStateException ex) {
                log.debug("Failed to send WS message to session {}", session.getId(), ex);
            }
        }
    }
}
