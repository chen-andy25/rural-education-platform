package com.example.rural_education_platform.filter;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Pattern RULE_PATTERN = Pattern.compile("^(\\d+)/(\\d+)([smhd])$");
    private static final int MAX_TRACKED_KEYS = 10_000;

    private final ObjectMapper objectMapper;
    private final RateLimitRule authLoginRule;
    private final RateLimitRule authRegisterRule;
    private final RateLimitRule authRefreshRule;
    private final RateLimitRule chatSendRule;
    private final RateLimitRule aiRule;
    private final Map<String, FixedWindowCounter> counters = new LinkedHashMap<>(128, 0.75f, true);
    private final Object counterLock = new Object();
    private final long maxTrackedWindowMillis;

    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.auth-login}") String authLoginRule,
            @Value("${app.rate-limit.auth-register}") String authRegisterRule,
            @Value("${app.rate-limit.auth-refresh}") String authRefreshRule,
            @Value("${app.rate-limit.chat-send}") String chatSendRule,
            @Value("${app.rate-limit.ai}") String aiRule) {
        this.objectMapper = objectMapper;
        this.authLoginRule = parseRule("app.rate-limit.auth-login", authLoginRule);
        this.authRegisterRule = parseRule("app.rate-limit.auth-register", authRegisterRule);
        this.authRefreshRule = parseRule("app.rate-limit.auth-refresh", authRefreshRule);
        this.chatSendRule = parseRule("app.rate-limit.chat-send", chatSendRule);
        this.aiRule = parseRule("app.rate-limit.ai", aiRule);
        this.maxTrackedWindowMillis = Math.max(
                Math.max(this.authLoginRule.windowMillis(), this.authRegisterRule.windowMillis()),
                Math.max(
                        Math.max(this.authRefreshRule.windowMillis(), this.chatSendRule.windowMillis()),
                        this.aiRule.windowMillis()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestUri = request.getRequestURI();
        if (!applyLimit(request, response, requestUri)) {
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean applyLimit(HttpServletRequest request, HttpServletResponse response, String requestUri) throws IOException {
        if ("POST".equalsIgnoreCase(request.getMethod()) && "/auth/login".equals(requestUri)) {
            return checkLimit(response, "auth-login", clientIpKey(request), authLoginRule);
        }
        if ("POST".equalsIgnoreCase(request.getMethod()) && "/auth/register".equals(requestUri)) {
            return checkLimit(response, "auth-register", clientIpKey(request), authRegisterRule);
        }
        if ("POST".equalsIgnoreCase(request.getMethod()) && "/auth/refresh".equals(requestUri)) {
            return checkLimit(response, "auth-refresh", clientIpKey(request), authRefreshRule);
        }
        if ("POST".equalsIgnoreCase(request.getMethod()) && isChatSendEndpoint(requestUri)) {
            return checkLimit(response, "chat-send", userOrRemoteKey(request), chatSendRule);
        }
        if (requestUri.startsWith("/admin/ai/")) {
            return checkLimit(response, "ai", userOrRemoteKey(request), aiRule);
        }
        return true;
    }

    private boolean checkLimit(HttpServletResponse response, String scope, String subjectKey, RateLimitRule rule) throws IOException {
        if (isAllowed(scope + "|" + subjectKey, rule)) {
            return true;
        }

        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Retry-After", String.valueOf(Math.max(1L, rule.windowMillis() / 1000L)));
        objectMapper.writeValue(response.getWriter(),
                Result.fail("Too many requests, please try again later", "RATE_LIMITED", 429));
        return false;
    }

    private boolean isAllowed(String key, RateLimitRule rule) {
        long now = System.currentTimeMillis();
        synchronized (counterLock) {
            cleanupExpiredCounters(now);
            FixedWindowCounter counter = counters.get(key);
            if (counter == null) {
                evictOldestCounterIfNeeded();
                counter = new FixedWindowCounter(now);
                counters.put(key, counter);
            }
            if (now - counter.windowStartedAt >= rule.windowMillis()) {
                counter.windowStartedAt = now;
                counter.requestCount = 0;
            }
            if (counter.requestCount >= rule.maxRequests()) {
                return false;
            }
            counter.requestCount++;
            return true;
        }
    }

    private String userOrRemoteKey(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserContextDTO principal && principal.getUserId() != null) {
            return "user:" + principal.getUserId();
        }
        return clientIpKey(request);
    }

    private String clientIpKey(HttpServletRequest request) {
        return "ip:" + request.getRemoteAddr();
    }

    private boolean isChatSendEndpoint(String requestUri) {
        return "/student/chat/send".equals(requestUri)
                || "/teacher/chats".equals(requestUri)
                || "/parent/chats".equals(requestUri);
    }

    private void cleanupExpiredCounters(long now) {
        Iterator<Map.Entry<String, FixedWindowCounter>> iterator = counters.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, FixedWindowCounter> entry = iterator.next();
            if (now - entry.getValue().windowStartedAt >= maxTrackedWindowMillis) {
                iterator.remove();
            }
        }
    }

    private void evictOldestCounterIfNeeded() {
        if (counters.size() < MAX_TRACKED_KEYS) {
            return;
        }
        Iterator<String> iterator = counters.keySet().iterator();
        if (iterator.hasNext()) {
            iterator.next();
            iterator.remove();
        }
    }

    private RateLimitRule parseRule(String propertyName, String rawRule) {
        Matcher matcher = RULE_PATTERN.matcher(rawRule == null ? "" : rawRule.trim());
        if (!matcher.matches()) {
            throw new IllegalStateException(propertyName + " must follow the format <count>/<window><unit>, for example 5/1m");
        }

        int maxRequests = Integer.parseInt(matcher.group(1));
        long windowSize = Long.parseLong(matcher.group(2));
        long multiplier = switch (matcher.group(3)) {
            case "s" -> 1000L;
            case "m" -> 60_000L;
            case "h" -> 3_600_000L;
            case "d" -> 86_400_000L;
            default -> throw new IllegalStateException("Unsupported rate limit unit: " + matcher.group(3));
        };
        return new RateLimitRule(maxRequests, windowSize * multiplier);
    }

    private static final class FixedWindowCounter {
        private long windowStartedAt;
        private int requestCount;

        private FixedWindowCounter(long now) {
            this.windowStartedAt = now;
        }
    }

    private record RateLimitRule(int maxRequests, long windowMillis) {
    }
}
