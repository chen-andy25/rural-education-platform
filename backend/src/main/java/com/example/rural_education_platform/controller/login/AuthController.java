package com.example.rural_education_platform.controller.login;

import com.example.rural_education_platform.dto.LoginDTO;
import com.example.rural_education_platform.dto.ProfileUpdateDTO;
import com.example.rural_education_platform.dto.RegisterDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.vo.LoginResponseVO;
import com.example.rural_education_platform.service.AuthRefreshTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthRefreshTokenService authRefreshTokenService;

    @Value("${app.refresh-token.name}")
    private String refreshTokenName;

    @Value("${app.refresh-token.path}")
    private String refreshTokenPath;

    @Value("${app.refresh-token.expires-days}")
    private int refreshTokenExpiresDays;

    @Value("${app.refresh-token.secure}")
    private boolean refreshTokenSecure;

    @Value("${app.refresh-token.same-site}")
    private String refreshTokenSameSite;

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
            if (refreshTokenName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void setRefreshCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        boolean secure = shouldUseSecureCookie(request);
        Cookie cookie = new Cookie(refreshTokenName, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath(refreshTokenPath);
        int maxAgeSeconds = refreshTokenExpiresDays * 24 * 60 * 60;
        cookie.setMaxAge(maxAgeSeconds);
        response.addCookie(cookie);
        response.setHeader(HttpHeaders.SET_COOKIE, buildRefreshCookieHeader(token, maxAgeSeconds, secure));
    }

    private void clearRefreshCookie(HttpServletRequest request, HttpServletResponse response) {
        boolean secure = shouldUseSecureCookie(request);
        Cookie cookie = new Cookie(refreshTokenName, null);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath(refreshTokenPath);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        response.setHeader(HttpHeaders.SET_COOKIE, buildRefreshCookieHeader("", 0, secure));
    }

    private String buildRefreshCookieHeader(String token, int maxAgeSeconds, boolean secure) {
        return ResponseCookie.from(refreshTokenName, token)
                .httpOnly(true)
                .secure(secure)
                .path(refreshTokenPath)
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .sameSite(resolveSameSite())
                .build()
                .toString();
    }

    private String resolveSameSite() {
        if ("Strict".equalsIgnoreCase(refreshTokenSameSite)) {
            return "Strict";
        }
        if ("Lax".equalsIgnoreCase(refreshTokenSameSite)) {
            return "Lax";
        }
        if ("None".equalsIgnoreCase(refreshTokenSameSite)) {
            return "None";
        }
        throw com.example.rural_education_platform.exception.AppException.internal("app.refresh-token.same-site must be Strict, Lax or None");
    }

    private boolean shouldUseSecureCookie(HttpServletRequest request) {
        if (!refreshTokenSecure || request == null) {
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
