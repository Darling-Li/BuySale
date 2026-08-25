package com.rice.trade.security;

import com.rice.trade.config.AdminDeviceProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AdminDeviceVerifier {

    private final AdminDeviceProperties properties;
    private final Set<String> allowedTokenHashes;

    public AdminDeviceVerifier(AdminDeviceProperties properties) {
        this.properties = properties;
        this.allowedTokenHashes = properties.getAllowedTokenHashes().stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean requiresVerification(Authentication authentication) {
        return properties.isEnabled() && authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> SystemRoles.ROLE_ADMIN.equals(authority.getAuthority())
                        || SystemRoles.ROLE_SUPER_ADMIN.equals(authority.getAuthority()));
    }

    public boolean isValidToken(String token) {
        return !properties.isEnabled() || token != null && !token.isBlank()
                && allowedTokenHashes.contains(sha256Hex(token.trim()));
    }

    public String headerName() {
        return properties.getHeaderName();
    }

    private String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
