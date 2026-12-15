package org.bank.apigateway.ratelimit;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Arrays;


/*Elle a un objectif très précis : lire et mettre en cache le corps (body) de la requête POST /api/v1/auth/login,
pour que d'autres filtres (typiquement un filtre de rate limiting) puissent le relire sans consommer le flux.*/

@Component
public class LoginRequestBodyCacheFilter implements GlobalFilter, Ordered {

    public static final String CACHED_LOGIN_BODY =
            LoginRequestBodyCacheFilter.class.getName() + ".CACHED_BODY";

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {
        ServerHttpRequest request = exchange.getRequest();

        boolean isLoginRequest =
                HttpMethod.POST.equals(request.getMethod())
                        && "/api/v1/auth/login".equals(
                        request.getPath().value()
                );

        if (!isLoginRequest) {
            return chain.filter(exchange);
        }

        return DataBufferUtils.join(request.getBody())
                .defaultIfEmpty(
                        exchange.getResponse()
                                .bufferFactory()
                                .wrap(new byte[0])
                )
                .flatMap(dataBuffer -> {
                    byte[] body = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(body);
                    DataBufferUtils.release(dataBuffer);

                    exchange.getAttributes().put(
                            CACHED_LOGIN_BODY,
                            body
                    );

                    ServerHttpRequest decoratedRequest =
                            new ServerHttpRequestDecorator(request) {
                                @Override
                                public Flux<DataBuffer> getBody() {
                                    return Flux.defer(() ->
                                            Flux.just(
                                                    exchange.getResponse()
                                                            .bufferFactory()
                                                            .wrap(Arrays.copyOf(
                                                                    body,
                                                                    body.length
                                                            ))
                                            )
                                    );
                                }
                            };

                    return chain.filter(
                            exchange.mutate()
                                    .request(decoratedRequest)
                                    .build()
                    );
                });
    }
}