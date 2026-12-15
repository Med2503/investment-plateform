package org.bank.apigateway.filter;

import org.bank.apigateway.security.GatewayUserPrincipal;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Component
public class AuthenticatedUserHeaderFilter
        implements GlobalFilter, Ordered {

    private static final String USER_ID_HEADER = "X-User-Id";

    private static final String USER_ROLE_HEADER = "X-User-Role";

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        return ReactiveSecurityContextHolder.getContext()

                .map(SecurityContext::getAuthentication)

                .map(Optional::ofNullable)

                .defaultIfEmpty(Optional.empty())

                .flatMap(authentication -> {

                    ServerHttpRequest request = exchange.getRequest()
                            .mutate()
                            .headers(headers -> {

                                // fais pas confiance au headers envoyes par le client
                                // mais fais confiance uniquement au spring security
                                headers.remove(USER_ID_HEADER);
                                headers.remove(USER_ROLE_HEADER);

                                authentication
                                        .filter(Authentication::isAuthenticated)
                                        .map(Authentication::getPrincipal)
                                        .filter(GatewayUserPrincipal.class::isInstance)
                                        .map(GatewayUserPrincipal.class::cast)
                                        .ifPresent(principal -> {

                                            headers.set(
                                                    USER_ID_HEADER,
                                                    principal.userId().toString()
                                            );

                                            headers.set(
                                                    USER_ROLE_HEADER,
                                                    principal.role()
                                            );
                                        });
                            })
                            .build();

                    return chain.filter(
                            exchange.mutate()
                                    .request(request)
                                    .build()
                    );
                });
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}