package com.rice.trade.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.trade.dto.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class AdminDeviceFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;
    private final AdminDeviceVerifier verifier;

    public AdminDeviceFilter(ObjectMapper objectMapper, AdminDeviceVerifier verifier) {
        this.objectMapper = objectMapper;
        this.verifier = verifier;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!isApiRequest(request)
                || !verifier.requiresVerification(authentication)
                || Boolean.TRUE.equals(request.getAttribute(TokenSessionFilter.ADMIN_DEVICE_VERIFIED_ATTRIBUTE))
                || verifier.isValidToken(request.getHeader(verifier.headerName()))) {
            filterChain.doFilter(request, response);
            return;
        }
        reject(response);
    }

    private boolean isApiRequest(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/api/")
                && !"OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.failure(
                HttpStatus.FORBIDDEN.value(),
                "当前电脑未授权管理员登录",
                null
        ));
    }
}
