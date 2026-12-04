package com.basespringboot.dto;

// Ce que l'API renvoie après un login réussi.
// tokenType = "Bearer" : indique au client comment envoyer le token (header "Authorization: Bearer <token>").
// expiresIn = durée de validité en secondes.
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
