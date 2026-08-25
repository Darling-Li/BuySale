package com.rice.trade.security;

import com.rice.trade.config.TokenSessionProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

public class TokenSessionFilter extends OncePerRequestFilter {

    public static final String ADMIN_DEVICE_VERIFIED_ATTRIBUTE =
            TokenSessionFilter.class.getName() + ".adminDeviceVerified";

    private final TokenSessionProperties properties;
    private final TokenSessionService tokenSessionService;
    private final UserDetailsService userDetailsService;

    public TokenSessionFilter(
            TokenSessionProperties properties,
            TokenSessionService tokenSessionService,
            UserDetailsService userDetailsService
    ) {
        this.properties = properties;
        this.tokenSessionService = tokenSessionService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (properties.isEnabled()
                && SecurityContextHolder.getContext().getAuthentication() == null
                && request.getRequestURI().startsWith("/api/")) {
            authenticateFromSession(request);
        }
        filterChain.doFilter(request, response);
    }

    private void authenticateFromSession(HttpServletRequest request) {
        String token = tokenSessionService.readToken(request);
        TokenSession session = tokenSessionService.findSession(token);
        if (session == null) {
            return;
        }
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(session.username());
        } catch (UsernameNotFoundException ex) {
            tokenSessionService.deleteSession(token);
            return;
        }
        if (!tokenSessionService.credentialsMatch(session, user)
                || !user.isEnabled() || !user.isAccountNonExpired() || !user.isAccountNonLocked()
                || !user.isCredentialsNonExpired()) {
            tokenSessionService.deleteSession(token);
            return;
        }
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                user,
                null,
                user.getAuthorities()
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        request.setAttribute(ADMIN_DEVICE_VERIFIED_ATTRIBUTE, session.adminDeviceVerified());
    }
}
