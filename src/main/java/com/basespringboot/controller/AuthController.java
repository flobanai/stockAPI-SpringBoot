package com.basespringboot.controller;

import com.basespringboot.dto.LoginRequest;
import com.basespringboot.dto.RegisterRequest;
import com.basespringboot.dto.TokenResponse;
import com.basespringboot.dto.UserResponse;
import com.basespringboot.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    // Public : créer un compte (rôle USER)
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    // Public : échanger login + mot de passe contre un token
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    // Protégé : renvoie l'utilisateur correspondant au token envoyé.
    // Spring a déjà vérifié le token ; @AuthenticationPrincipal nous donne son contenu.
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return service.me(jwt.getSubject()); // subject = le username mis dans le token
    }
}
