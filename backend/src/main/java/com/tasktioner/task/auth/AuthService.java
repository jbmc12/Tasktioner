package com.tasktioner.task.auth;

import com.tasktioner.task.common.ConflictException;
import com.tasktioner.task.common.InvalidCredentialsException;
import com.tasktioner.task.user.ProfileResponse;
import com.tasktioner.task.user.User;
import com.tasktioner.task.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates accounts and signs users in. Both return a fresh token. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param userRepository  access to the {@code users} table
     * @param passwordEncoder BCrypt, from {@code SecurityConfig}
     * @param tokenService    issues the JWT
     */
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /**
     * Creates a new account and signs it in.
     *
     * <p>The username and email are checked first so the user gets a clear message saying which one is taken.
     * The unique constraints in the database are the final guarantee (see {@code ApiExceptionHandler}).</p>
     *
     * @param request validated registration data
     * @return a token for the new account plus its profile
     * @throws ConflictException if the username or the email is already registered ({@code 409})
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("The username \"" + username + "\" is already taken.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = userRepository.save(new User(username, email, passwordEncoder.encode(request.password())));
        return toResponse(user);
    }

    /**
     * Checks a username and password.
     *
     * <p>{@code passwordEncoder.matches} hashes the given password with the salt stored inside the saved hash
     * and compares the results; the original password is never recovered.</p>
     *
     * @param request validated login data
     * @return a token plus the user's profile
     * @throws InvalidCredentialsException if the username doesn't exist or the password is wrong ({@code 401})
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username().trim())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new InvalidCredentialsException("Wrong username or password."));
        return toResponse(user);
    }

    /**
     * Issues a token for the user and packs it with their profile.
     *
     * @param user the authenticated user
     * @return a new token and the user's profile
     */
    private AuthResponse toResponse(User user) {
        TokenService.IssuedToken token = tokenService.issueFor(user);
        return new AuthResponse(token.value(), token.expiresAt(), ProfileResponse.from(user));
    }
}
