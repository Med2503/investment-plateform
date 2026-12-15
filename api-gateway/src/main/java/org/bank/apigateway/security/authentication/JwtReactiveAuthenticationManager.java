package org.bank.apigateway.security.authentication;

import lombok.RequiredArgsConstructor;
import org.bank.apigateway.security.GatewayUserPrincipal;
import org.bank.apigateway.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Locale;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class JwtReactiveAuthenticationManager
        implements ReactiveAuthenticationManager {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("ADMIN", "CUSTOMER");

    private final JwtService jwtService;

    @Override
    public Mono<Authentication> authenticate(
            Authentication authentication
    ) {

        return Mono.<Authentication>fromCallable(() -> {

            if (!(authentication instanceof
                    UsernamePasswordAuthenticationToken)) {

                throw new BadCredentialsException(
                        "Unsupported authentication type"
                );
            }

            String token = (String) authentication.getCredentials();

            if (token == null || token.isBlank()) {
                throw new BadCredentialsException(
                        "Missing JWT token"
                );
            }

            GatewayUserPrincipal principal =
                    jwtService.extractPrincipal(token);

            String role = normalizeRole(principal.role());

            if (!ALLOWED_ROLES.contains(role)) {
                throw new BadCredentialsException(
                        "Unauthorized JWT role"
                );
            }

            GatewayUserPrincipal authenticatedPrincipal =
                    new GatewayUserPrincipal(
                            principal.userId(),
                            principal.username(),
                            role
                    );

            return UsernamePasswordAuthenticationToken.authenticated(
                    authenticatedPrincipal,
                    null,
                    Set.of(
                            new SimpleGrantedAuthority("ROLE_" + role)
                    )
            );

        }).onErrorMap(
                exception -> !(exception instanceof
                        BadCredentialsException),
                exception -> new BadCredentialsException(
                        "Invalid or expired JWT",
                        exception
                )
        );
    }

    private String normalizeRole(String role) {

        String normalized = role
                .trim()
                .toUpperCase(Locale.ROOT);

        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }

        return normalized;
    }
}