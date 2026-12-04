package com.basespringboot.service;

import com.basespringboot.dto.LoginRequest;
import com.basespringboot.dto.RegisterRequest;
import com.basespringboot.dto.TokenResponse;
import com.basespringboot.dto.UserResponse;
import com.basespringboot.entity.AppUser;
import com.basespringboot.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * La logique métier de l'authentification : inscription, connexion, "qui suis-je".
 */
@Service
public class AuthService {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AppUserRepository repository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {
        if (repository.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nom d'utilisateur déjà pris");
        }
        AppUser user = new AppUser();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password())); // on stocke le hash, pas le mot de passe
        user.setRole("USER");                                         // jamais ADMIN via l'inscription
        user = repository.save(user);
        return toResponse(user);
    }

    public TokenResponse login(LoginRequest request) {
        try {
            // Vérifie le couple login/mot de passe (via AppUserDetailsService + BCrypt).
            // Lève une exception si l'utilisateur n'existe pas ou si le mot de passe est faux.
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (AuthenticationException e) {
            // Même message dans les deux cas : on ne dit pas à un attaquant si le login existe.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }

        AppUser user = repository.findByUsername(request.username()).orElseThrow();
        String token = jwtService.generateToken(user);
        return new TokenResponse(token, "Bearer", jwtService.getExpirationSeconds());
    }

    public UserResponse me(String username) {
        AppUser user = repository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return toResponse(user);
    }

    private UserResponse toResponse(AppUser u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getRole());
    }
}
