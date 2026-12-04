package com.tasktioner.task.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public endpoints (no token needed) to create an account and to sign in. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param authService account and login logic
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * {@code POST /api/auth/register}
     *
     * @param request username, email and password; invalid values give {@code 400}
     * @return token and profile of the new account, {@code 201 Created}; {@code 409} if the username or email exists
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /**
     * {@code POST /api/auth/login}
     *
     * @param request username and password
     * @return token and profile, {@code 200}; {@code 401} if the credentials are wrong
     */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
