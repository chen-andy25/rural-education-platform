package com.example.rural_education_platform.filter;

import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.exception.AppException;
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
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Pattern RULE_PATTERN = Pattern.compile("^(\\d+)/(\\d+)([smhd])$");
    private static final int MAX_TRACKED_KEYS = 10_000;
    private static final Set<String> CHAT_SEND_ENDPOINTS = Set.of(
            "/student/chat/send",
            "/teacher/chats",
            "/parent/chats");

    private final ObjectMapper objectMapper;
    private final RateLimitRule authLoginRule;
    private final RateLimitRule authRegisterRule;
    private final RateLimitRule authRefreshRule;
    private final RateLimitRule chatSendRule;
    private final RateLimitRule aiRule;
    private final Map<String, SlidingWindowCounter> counters = new LinkedHashMap<>(128, 0.75f, true);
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
        String requestUri = normalizeRequestUri(request.getRequestURI());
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
        if (requestUri.startsWith("/admin/ai/") || "/ai/chat".equals(requestUri)) {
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
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("success", false);
        payload.put("status", "error");
        payload.put("data", null);
        payload.put("message", "Too many requests, please try again later");
        payload.put("error", "RATE_LIMITED");
        payload.put("status_code", 429);
        payload.put("total", null);
        objectMapper.writeValue(response.getWriter(), payload);
        return false;
    }

    private boolean isAllowed(String key, RateLimitRule rule) {
        long now = System.currentTimeMillis();
        synchronized (counterLock) {
            cleanupExpiredCounters(now);
            SlidingWindowCounter counter = counters.get(key);
            if (counter == null) {
                evictOldestCounterIfNeeded();
                counter = new SlidingWindowCounter();
                counters.put(key, counter);
            }
            counter.evictExpired(now, rule.windowMillis());
            if (counter.requestCount() >= rule.maxRequests()) {
                return false;
            }
            counter.addRequest(now);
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
        return CHAT_SEND_ENDPOINTS.contains(normalizeRequestUri(requestUri));
    }

    private String normalizeRequestUri(String requestUri) {
        if (!StringUtils.hasText(requestUri)) {
            return "";
        }
        return requestUri.endsWith("/") && requestUri.length() > 1
                ? requestUri.substring(0, requestUri.length() - 1)
                : requestUri;
    }

    private void cleanupExpiredCounters(long now) {
        Iterator<Map.Entry<String, SlidingWindowCounter>> iterator = counters.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, SlidingWindowCounter> entry = iterator.next();
            SlidingWindowCounter counter = entry.getValue();
            counter.evictExpired(now, maxTrackedWindowMillis);
            if (counter.isEmpty()) {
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
            throw AppException.internal(propertyName + " must follow the format <count>/<window><unit>, for example 5/1m");
        }

        int maxRequests = Integer.parseInt(matcher.group(1));
        long windowSize = Long.parseLong(matcher.group(2));
        long multiplier = switch (matcher.group(3)) {
            case "s" -> 1000L;
            case "m" -> 60_000L;
            case "h" -> 3_600_000L;
            case "d" -> 86_400_000L;
            default -> throw AppException.internal("Unsupported rate limit unit: " + matcher.group(3));
        };
        return new RateLimitRule(maxRequests, windowSize * multiplier);
    }

    private static final class SlidingWindowCounter {
        private final ArrayDeque<Long> requestTimestamps = new ArrayDeque<>();

        private void addRequest(long timestamp) {
            requestTimestamps.addLast(timestamp);
        }

        private void evictExpired(long now, long windowMillis) {
            long lowerBound = now - windowMillis;
            while (!requestTimestamps.isEmpty() && requestTimestamps.peekFirst() <= lowerBound) {
                requestTimestamps.removeFirst();
            }
        }

        private int requestCount() {
            return requestTimestamps.size();
        }

        private boolean isEmpty() {
            return requestTimestamps.isEmpty();
        }
    }

    private record RateLimitRule(int maxRequests, long windowMillis) {
    }
}
