package com.rice.trade.controller;

import com.rice.trade.dto.AuthMeResponse;
import com.rice.trade.dto.LoginRequest;
import com.rice.trade.security.AdminDeviceVerifier;
import com.rice.trade.security.SystemRoles;
import com.rice.trade.security.TokenSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenSessionService tokenSessionService;
    private final AdminDeviceVerifier adminDeviceVerifier;

    public AuthController(
            AuthenticationManager authenticationManager,
            TokenSessionService tokenSessionService,
            AdminDeviceVerifier adminDeviceVerifier
    ) {
        this.authenticationManager = authenticationManager;
        this.tokenSessionService = tokenSessionService;
        this.adminDeviceVerifier = adminDeviceVerifier;
    }

    @PostMapping("/login")
    public AuthMeResponse login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(loginRequest.username(), loginRequest.password())
        );
        String deviceToken = request.getHeader(adminDeviceVerifier.headerName());
        boolean deviceVerified = adminDeviceVerifier.isValidToken(deviceToken);
        if (adminDeviceVerifier.requiresVerification(authentication) && !deviceVerified) {
            throw new AccessDeniedException("当前电脑未授权管理员登录");
        }
        String token = tokenSessionService.createSession(authentication, deviceVerified);
        tokenSessionService.writeSessionCookie(response, token);
        return currentUser(authentication);
    }

    @GetMapping("/me")
    public AuthMeResponse me(Authentication authentication) {
        return currentUser(authentication);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        tokenSessionService.deleteSession(tokenSessionService.readToken(request));
        tokenSessionService.clearSessionCookie(response);
    }

    private AuthMeResponse currentUser(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replace("ROLE_", ""))
                .toList();
        return new AuthMeResponse(
                authentication.getName(),
                roles,
                roles.contains(SystemRoles.ADMIN) || roles.contains(SystemRoles.SUPER_ADMIN)
        );
    }
}
