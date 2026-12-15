package org.bank.apigateway.ratelimit;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component("ipKeyResolver")
public class IPKeyResolver implements KeyResolver {

    @Override
    public Mono<String> resolve(
            ServerWebExchange exchange
    ) {
        return Mono.fromSupplier(() -> {
            var remoteAddress = exchange.getRequest().getRemoteAddress();

            if (remoteAddress == null || remoteAddress.getAddress() == null) {
                return null;
            }

            return "ip:" + remoteAddress.getAddress().getHostAddress();
        });
    }
}