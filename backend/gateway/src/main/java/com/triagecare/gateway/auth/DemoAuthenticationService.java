package com.triagecare.gateway.auth;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DemoAuthenticationService {

    private static final Map<String, AuthenticatedUser> USERS = Map.of(
            "admin", new AuthenticatedUser("admin", "Administrateur TriageCare", "ADMIN"),
            "doctor", new AuthenticatedUser("doctor", "Dr. Démo", "DOCTOR"),
            "nurse", new AuthenticatedUser("nurse", "Infirmier Démo", "NURSE"),
            "lab", new AuthenticatedUser("lab", "Laborantin Démo", "LAB_TECHNICIAN"),
            "cashier", new AuthenticatedUser("cashier", "Caissier Démo", "CASHIER"),
            "reception", new AuthenticatedUser("reception", "Réceptionniste Démo", "RECEPTIONIST"));

    private final String demoPassword;

    DemoAuthenticationService(@Value("${triagecare.security.demo-password:demo}") String demoPassword) {
        this.demoPassword = demoPassword;
    }

    public AuthenticatedUser authenticate(String username, String password) {
        AuthenticatedUser user = USERS.get(username == null ? "" : username.strip().toLowerCase());
        if (user == null || password == null || !demoPassword.equals(password)) {
            throw new InvalidCredentialsException();
        }
        return user;
    }
}
