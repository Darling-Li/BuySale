package com.rice.trade.security;

public record TokenSession(String username, String credentialsFingerprint, boolean adminDeviceVerified) {
}
