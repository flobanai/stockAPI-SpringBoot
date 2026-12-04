package com.basespringboot.dto;

import jakarta.validation.constraints.NotBlank;

// Ce que le client envoie pour se connecter : POST /api/auth/login
public record LoginRequest(
    @NotBlank String username,
    @NotBlank String password
) {}
