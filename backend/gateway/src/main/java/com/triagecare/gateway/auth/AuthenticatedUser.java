package com.triagecare.gateway.auth;

public record AuthenticatedUser(
        String username,
        String displayName,
        String role) {}
