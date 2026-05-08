package com.trackflow.bff.auth.api;

import com.trackflow.bff.auth.application.AuthBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the small personal auth surface needed before the frontend builds auth-aware screens.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth")
public class AuthController {

    private final AuthBffService authBffService;

    public AuthController(AuthBffService authBffService) {
        this.authBffService = authBffService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register one personal user and return a bearer token")
    public AuthTokenResponse register(@Valid @RequestBody RegisterRequest request) {
        return authBffService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate one personal user and return a bearer token")
    public AuthTokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authBffService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Return the identity of the authenticated user")
    public AuthUserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authBffService.me(jwt);
    }
}
