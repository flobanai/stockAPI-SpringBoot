package com.basespringboot.dto;

// Infos publiques d'un utilisateur. Le mot de passe (même hashé) n'est JAMAIS renvoyé.
public record UserResponse(Long id, String username, String role) {}
