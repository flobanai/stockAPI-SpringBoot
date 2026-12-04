package com.basespringboot.service;

import com.basespringboot.entity.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Fabrique un token JWT pour un utilisateur.
 * Un JWT = 3 parties séparées par des points : header.payload.signature
 *  - header    : l'algorithme de signature (HS256)
 *  - payload   : les "claims" = les infos sur l'utilisateur (nom, rôle, expiration...)
 *  - signature : calculée avec la clé secrète, empêche de modifier le token
 */
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expirationMinutes;

    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        this.jwtEncoder = jwtEncoder;
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(AppUser user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("cafeteria-api")                                  // qui a créé le token
                .subject(user.getUsername())                              // pour qui
                .issuedAt(now)                                            // quand
                .expiresAt(now.plus(expirationMinutes, ChronoUnit.MINUTES)) // jusqu'à quand
                .claim("role", user.getRole())                            // son rôle (lu par SecurityConfig)
                .build();

        // On précise HS256 : c'est l'algorithme qui correspond à notre clé secrète.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }
}
