package com.medichannel.api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
public class CacheControlHeadersFilter extends OncePerRequestFilter {

    private static final String PUBLIC_CACHE = "public, max-age=300";
    private static final String NO_STORE = "no-store";

    private static final Set<String> PUBLIC_CACHE_PATHS = Set.of(
            "/api/specialisations/public",
            "/api/doctors/public"
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (HttpMethod.GET.matches(request.getMethod())) {
            String path = request.getRequestURI();
            if (path != null && PUBLIC_CACHE_PATHS.contains(path)) {
                response.setHeader(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE);
            } else if (path != null && path.startsWith("/api/")) {
                response.setHeader(HttpHeaders.CACHE_CONTROL, NO_STORE);
            }
        }

        filterChain.doFilter(request, response);
    }
}
