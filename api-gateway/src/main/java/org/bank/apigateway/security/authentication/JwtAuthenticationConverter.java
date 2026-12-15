package org.bank.apigateway.security.authentication;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationConverter
        implements ServerAuthenticationConverter {

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public Mono<Authentication> convert(
            ServerWebExchange exchange
    ) {

        String authorization = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authorization == null) {
            return Mono.empty();
        }

        if (!authorization.regionMatches(
                true,
                0,
                BEARER_PREFIX,
                0,
                BEARER_PREFIX.length()
        )) {
            return Mono.empty();
        }

        String token = authorization
                .substring(BEARER_PREFIX.length())
                .trim();

        if (token.isBlank()) {
            return Mono.error(
                    new BadCredentialsException(
                            "Bearer token is empty"
                    )
            );
        }

        return Mono.just(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        token,
                        token
                )
        );
    }
}