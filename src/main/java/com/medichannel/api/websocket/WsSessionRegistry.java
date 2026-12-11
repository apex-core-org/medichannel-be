package com.medichannel.api.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WsSessionRegistry {

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_ROLE = "role";
    public static final String ATTR_PRINCIPAL = "principal";

    private final Map<Long, Set<WebSocketSession>> sessionsByUser = new ConcurrentHashMap<>();
    private final Set<WebSocketSession> allSessions = ConcurrentHashMap.newKeySet();

    public void register(Long userId, WebSocketSession session) {
        sessionsByUser
                .computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet())
                .add(session);
        allSessions.add(session);
    }

    /** Guest sockets receive broadcasts only; they are not keyed by userId. */
    public void registerGuest(WebSocketSession session) {
        allSessions.add(session);
    }

    public void unregister(WebSocketSession session) {
        allSessions.remove(session);
        Object userIdAttr = session.getAttributes().get(ATTR_USER_ID);
        if (!(userIdAttr instanceof Long userId)) {
            return;
        }
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        if (sessions == null) {
            return;
        }
        sessions.remove(session);
        if (sessions.isEmpty()) {
            sessionsByUser.remove(userId, sessions);
        }
    }

    public Set<WebSocketSession> sessionsForUser(Long userId) {
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(sessions);
    }

    public Set<WebSocketSession> allSessions() {
        return Collections.unmodifiableSet(allSessions);
    }
}
