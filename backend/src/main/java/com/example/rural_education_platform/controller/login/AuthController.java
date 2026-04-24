package com.example.rural_education_platform.controller.login;

import com.example.rural_education_platform.config.RefreshTokenProperties;
import com.example.rural_education_platform.dto.LoginDTO;
import com.example.rural_education_platform.dto.ProfileUpdateDTO;
import com.example.rural_education_platform.dto.RegisterDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.vo.LoginResponseVO;
import com.example.rural_education_platform.service.AuthRefreshTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthRefreshTokenService authRefreshTokenService;
    private final RefreshTokenProperties refreshTokenProperties;

    @PostMapping("/login")
    public ResponseEntity<Result> login(
            @Valid @RequestBody LoginDTO loginDTO,
            HttpServletRequest request,
            HttpServletResponse response) {
        Result serviceResult = authRefreshTokenService.login(loginDTO);
        LoginResponseVO loginResponse = (LoginResponseVO) serviceResult.getData();
        setRefreshCookie(request, response, loginResponse.getToken());
        return ResponseEntity.ok(Result.ok(toAuthPayload(loginResponse), "Login successful"));
    }

    @PostMapping("/register")
    public ResponseEntity<Result> register(@Valid @RequestBody RegisterDTO registerDTO) {
        return ResponseEntity.status(201).body(authRefreshTokenService.register(registerDTO));
    }

    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Result> updateProfile(@Valid @RequestBody ProfileUpdateDTO profileUpdateDTO) {
        UserContextDTO currentUser = currentUser();
        return ResponseEntity.ok(authRefreshTokenService.updateProfile(profileUpdateDTO, currentUser));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Result> getUserInfo() {
        UserContextDTO currentUser = currentUser();
        return ResponseEntity.ok(authRefreshTokenService.getUserInfo(currentUser));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Result> refreshToken(HttpServletRequest request, HttpServletResponse response) {
        Result serviceResult = authRefreshTokenService.refreshToken(extractRefreshToken(request));
        LoginResponseVO loginResponse = (LoginResponseVO) serviceResult.getData();
        setRefreshCookie(request, response, loginResponse.getToken());
        return ResponseEntity.ok(Result.ok(toAuthPayload(loginResponse), "Token refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Result> logout(HttpServletRequest request, HttpServletResponse response) {
        authRefreshTokenService.logout(extractRefreshToken(request));
        clearRefreshCookie(request, response);
        return ResponseEntity.ok(Result.ok(null, "Logout successful"));
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof UserContextDTO userContextDTO ? userContextDTO : null;
    }

    private Map<String, Object> toAuthPayload(LoginResponseVO loginResponse) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", loginResponse.getUser());
        payload.put("access_token", loginResponse.getAccessToken());
        return payload;
    }

    private String extractRefreshToken(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (refreshTokenProperties.getName().equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void setRefreshCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        boolean secure = shouldUseSecureCookie(request);
        Cookie cookie = new Cookie(refreshTokenProperties.getName(), token);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath(refreshTokenProperties.getPath());
        int maxAgeSeconds = refreshTokenProperties.getExpiresDays() * 24 * 60 * 60;
        cookie.setMaxAge(maxAgeSeconds);
        response.addCookie(cookie);
        response.setHeader(HttpHeaders.SET_COOKIE, buildRefreshCookieHeader(token, maxAgeSeconds, secure));
    }

    private void clearRefreshCookie(HttpServletRequest request, HttpServletResponse response) {
        boolean secure = shouldUseSecureCookie(request);
        Cookie cookie = new Cookie(refreshTokenProperties.getName(), null);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath(refreshTokenProperties.getPath());
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        response.setHeader(HttpHeaders.SET_COOKIE, buildRefreshCookieHeader("", 0, secure));
    }

    private String buildRefreshCookieHeader(String token, int maxAgeSeconds, boolean secure) {
        return ResponseCookie.from(refreshTokenProperties.getName(), token)
                .httpOnly(true)
                .secure(secure)
                .path(refreshTokenProperties.getPath())
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .sameSite(resolveSameSite())
                .build()
                .toString();
    }

    private String resolveSameSite() {
        String sameSite = refreshTokenProperties.getSameSite();
        if ("Strict".equalsIgnoreCase(sameSite)) {
            return "Strict";
        }
        if ("Lax".equalsIgnoreCase(sameSite)) {
            return "Lax";
        }
        if ("None".equalsIgnoreCase(sameSite)) {
            return "None";
        }
        throw AppException.internal("app.refresh-token.same-site must be Strict, Lax or None");
    }

    private boolean shouldUseSecureCookie(HttpServletRequest request) {
        if (!refreshTokenProperties.isSecure() || request == null) {
            return false;
        }
        if (!isHttpsRequest(request)) {
            return false;
        }
        return !isLocalHost(resolveHost(request));
    }

    private boolean isHttpsRequest(HttpServletRequest request) {
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        if (forwardedProto != null && forwardedProto.equalsIgnoreCase("https")) {
            return true;
        }
        return request.isSecure();
    }

    private String resolveHost(HttpServletRequest request) {
        String hostHeader = request.getHeader("Host");
        if (hostHeader != null && !hostHeader.isBlank()) {
            int separatorIndex = hostHeader.indexOf(':');
            return separatorIndex >= 0 ? hostHeader.substring(0, separatorIndex) : hostHeader;
        }
        return request.getServerName();
    }

    private boolean isLocalHost(String host) {
        if (host == null || host.isBlank()) {
            return true;
        }
        return "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host)
                || "::1".equals(host)
                || "[::1]".equalsIgnoreCase(host);
    }
}
