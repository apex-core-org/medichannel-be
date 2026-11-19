package com.medichannel.api.common.http;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the caller IP for audit/logging, including proxies that set X-Forwarded-For.
 */
public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String remote = request.getRemoteAddr();
        return (remote == null || remote.isBlank()) ? null : remote.trim();
    }
}
