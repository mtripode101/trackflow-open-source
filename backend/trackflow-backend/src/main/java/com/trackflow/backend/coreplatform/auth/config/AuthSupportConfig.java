package com.trackflow.backend.coreplatform.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Provides the small set of crypto support needed by the backend auth services.
 * The backend persists password hashes, but it does not expose a full security layer in this wave.
 */
@Configuration
public class AuthSupportConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt keeps password storage safe without introducing a larger auth framework here.
        return new BCryptPasswordEncoder();
    }
}
