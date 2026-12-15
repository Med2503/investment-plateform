package org.bank.apigateway.ratelimit;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component("userKeyResolver")
public class UserKeyResolver implements KeyResolver {

    private static final String USER_ID_HEADER = "X-User-Id";

    @Override
    public Mono<String> resolve(ServerWebExchange exchange) {
        return Mono.defer(() -> {
            String userId = exchange.getRequest()
                    .getHeaders()
                    .getFirst(USER_ID_HEADER);

            if (!StringUtils.hasText(userId)) {
                return Mono.empty();
            }

            return Mono.just("user:" + userId.trim());
        });
    }
}