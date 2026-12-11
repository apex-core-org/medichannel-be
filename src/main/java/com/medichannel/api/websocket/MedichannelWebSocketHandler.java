package com.medichannel.api.websocket;

import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.services.ConsultationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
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
    private final ConsultationService consultationService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(WsSessionRegistry.ATTR_USER_ID);
        String role = (String) session.getAttributes().get(WsSessionRegistry.ATTR_ROLE);
        if (userId == null) {
            registry.registerGuest(session);
            pusher.sendToSession(session, WsMessageType.CONNECTED, Map.of(
                    "role", role == null || role.isBlank() ? "GUEST" : role
            ));
            log.debug("WS connected guest sessionId={}", session.getId());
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
        JsonNode root;
        String type;
        try {
            root = jsonMapper.readTree(message.getPayload());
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

        if (WsMessageType.TYPING.equals(type)) {
            handleTyping(session, root.get("payload"));
            return;
        }

        pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                "code", "UNKNOWN_TYPE",
                "message", "Unsupported message type: " + type
        ));
    }

    private void handleTyping(WebSocketSession session, JsonNode payload) {
        Object principalAttr = session.getAttributes().get(WsSessionRegistry.ATTR_PRINCIPAL);
        if (!(principalAttr instanceof UserPrincipal principal)) {
            pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                    "code", "UNAUTHENTICATED",
                    "message", "WebSocket session is not authenticated"
            ));
            return;
        }

        if (principal.getAuthorities().stream()
                .noneMatch(a -> "CONSULTATION_WRITE".equals(a.getAuthority()))) {
            return;
        }

        if (payload == null || payload.isNull() || !payload.isObject()) {
            pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                    "code", "INVALID_TYPING",
                    "message", "TYPING payload requires consultationId and typing"
            ));
            return;
        }

        JsonNode consultationIdNode = payload.get("consultationId");
        JsonNode typingNode = payload.get("typing");
        if (consultationIdNode == null || consultationIdNode.isNull() || !consultationIdNode.isNumber()
                || typingNode == null || typingNode.isNull() || !typingNode.isBoolean()) {
            pusher.sendToSession(session, WsMessageType.ERROR, Map.of(
                    "code", "INVALID_TYPING",
                    "message", "TYPING payload requires consultationId (number) and typing (boolean)"
            ));
            return;
        }

        long consultationId = consultationIdNode.longValue();
        boolean typing = typingNode.booleanValue();
        try {
            consultationService.setTyping(consultationId, typing, principal);
        } catch (AccessDeniedException | ResourceNotFoundException | BadRequestException ex) {
            // Ephemeral presence: ignore unauthorized / ended consultations quietly.
            log.debug(
                    "Ignored TYPING from userId={} consultationId={}: {}",
                    principal.getId(),
                    consultationId,
                    ex.getMessage()
            );
        } catch (RuntimeException ex) {
            log.warn("Failed to process TYPING from userId={}", principal.getId(), ex);
        }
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
