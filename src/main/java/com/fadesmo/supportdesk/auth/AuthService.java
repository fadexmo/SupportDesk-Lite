package com.fadesmo.supportdesk.auth;

import com.fadesmo.supportdesk.config.JwtProperties;
import com.fadesmo.supportdesk.exception.BadRequestException;
import com.fadesmo.supportdesk.security.AuthenticatedUser;
import com.fadesmo.supportdesk.security.JwtService;
import com.fadesmo.supportdesk.user.Role;
import com.fadesmo.supportdesk.user.User;
import com.fadesmo.supportdesk.user.UserRepository;
import com.fadesmo.supportdesk.user.UserResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("Email is already registered");
        }

        User user = new User(
                request.fullName(),
                email,
                passwordEncoder.encode(request.password()),
                Role.CUSTOMER);
        userRepository.save(user);
        return responseFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        return responseFor(principal.getUser());
    }

    private AuthResponse responseFor(User user) {
        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtProperties.expirationMinutes(),
                UserResponse.from(user));
    }
}
