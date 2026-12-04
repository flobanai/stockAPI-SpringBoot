package com.basespringboot.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Configuration centrale de la sécurité :
 * - quelles routes sont publiques / réservées aux connectés / aux admins
 * - comment on vérifie un token JWT reçu
 * - comment on fabrique un token JWT
 * - comment on vérifie un login / mot de passe
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ---------- 1. Les règles d'accès ----------
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Pas de formulaire HTML ni de cookie de session : la protection CSRF est inutile
            // (sinon tous les POST/PUT/DELETE seraient refusés en 403).
            .csrf(csrf -> csrf.disable())
            // STATELESS : le serveur ne garde aucune session, chaque requête doit apporter son token.
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Ouvert à tous : s'inscrire et se connecter (sinon impossible d'obtenir un token !)
                .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                // /error : page interne où Spring renvoie les erreurs (400, 404...).
                // Sans ça, une erreur 400 serait transformée en 401.
                .requestMatchers("/error").permitAll()
                // Lire le stock : il suffit d'être connecté (USER ou ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                // Tout le reste (créer, modifier, supprimer) : ADMIN uniquement
                .anyRequest().hasRole("ADMIN"))
            // Active la lecture du header "Authorization: Bearer <token>" sur chaque requête.
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    // ---------- 2. La clé secrète qui signe les tokens ----------
    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        // HS256 = signature avec une clé secrète partagée. Il faut au moins 256 bits (32 octets).
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // Fabrique les tokens (utilisé par JwtService au moment du login)
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    // Vérifie les tokens reçus : signature correcte ? pas expiré ?
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    // ---------- 3. Du token vers les rôles Spring ----------
    // Notre token contient "role": "ADMIN". Spring, lui, attend une autorité "ROLE_ADMIN"
    // pour que hasRole("ADMIN") fonctionne. Ce convertisseur fait la traduction.
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("role");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    // ---------- 4. Vérifier un login / mot de passe ----------
    // BCrypt : transforme un mot de passe en hash non réversible (on ne stocke jamais le mot de passe en clair).
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Utilisé au login : charge l'utilisateur en base (AppUserDetailsService)
    // puis compare le mot de passe reçu avec le hash stocké.
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
