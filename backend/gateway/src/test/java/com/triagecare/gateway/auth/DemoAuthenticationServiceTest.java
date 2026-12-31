package com.triagecare.gateway.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DemoAuthenticationServiceTest {

    private final DemoAuthenticationService authentication =
            new DemoAuthenticationService("demo");

    @Test
    void authenticatesTheDemoUsersWithTheirRole() {
        AuthenticatedUser doctor = authentication.authenticate("doctor", "demo");

        assertThat(doctor.username()).isEqualTo("doctor");
        assertThat(doctor.role()).isEqualTo("DOCTOR");
        assertThat(doctor.displayName()).isEqualTo("Dr. Démo");
    }

    @Test
    void rejectsAnUnknownUserOrWrongPassword() {
        assertThatThrownBy(() -> authentication.authenticate("unknown", "demo"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> authentication.authenticate("doctor", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
