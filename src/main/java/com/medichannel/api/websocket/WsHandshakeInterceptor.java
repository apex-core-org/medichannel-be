package com.medichannel.api.websocket;

import com.medichannel.api.security.JwtService;
import com.medichannel.api.security.UserPrincipal;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtService jwtService;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }
        String token = servletRequest.getServletRequest().getParameter("token");
        if (token == null || token.isBlank()) {
            // Guest / public session page: broadcast-only (QUEUE_UPDATE), no user pushes.
            attributes.put(WsSessionRegistry.ATTR_ROLE, "GUEST");
            return true;
        }
        try {
            UserPrincipal principal = jwtService.parseWsToken(token.trim());
            attributes.put(WsSessionRegistry.ATTR_PRINCIPAL, principal);
            attributes.put(WsSessionRegistry.ATTR_USER_ID, principal.getId());
            attributes.put(WsSessionRegistry.ATTR_ROLE, principal.getRole());
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // no-op
    }
}
