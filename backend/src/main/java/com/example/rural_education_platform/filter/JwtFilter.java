package com.example.rural_education_platform.filter;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);

        if (StringUtils.hasText(token)) {
            try {
                if (jwtUtil.isTokenExpired(token)) {
                    sendAuthError(response, "AUTH_TOKEN_EXPIRED", "Access token expired");
                    return;
                }

                Claims claims = jwtUtil.parse(token);
                UserContextDTO principal = new UserContextDTO();
                principal.setUserId(Integer.parseInt(claims.getSubject()));
                principal.setUsername(claims.get("username", String.class));
                principal.setRole(claims.get("role", String.class));

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + principal.getRole().toUpperCase())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (ExpiredJwtException ex) {
                sendAuthError(response, "AUTH_TOKEN_EXPIRED", "Access token expired");
                return;
            } catch (JwtException | IllegalArgumentException ex) {
                sendAuthError(response, "AUTH_INVALID_TOKEN", "Invalid access token");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            request.setAttribute("ACCESS_TOKEN", token);
            return token;
        }
        return null;
    }

    private void sendAuthError(HttpServletResponse response, String errorCode, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        Result body = Result.fail(message, errorCode, HttpServletResponse.SC_UNAUTHORIZED);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
