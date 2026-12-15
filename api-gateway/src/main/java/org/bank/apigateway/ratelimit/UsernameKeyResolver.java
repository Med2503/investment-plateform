package org.bank.apigateway.ratelimit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;

@Slf4j
@Component("usernameKeyResolver")
@RequiredArgsConstructor
public class UsernameKeyResolver implements KeyResolver {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<String> resolve(ServerWebExchange exchange) {
        return Mono.fromSupplier(() -> {
            byte[] body = exchange.getAttribute(
                    LoginRequestBodyCacheFilter.CACHED_LOGIN_BODY
            );

            if (body == null || body.length == 0) {
                return null;
            }

            try {
                JsonNode json = objectMapper.readTree(body);

                JsonNode usernameNode = json.get("username");

                if (usernameNode == null || !usernameNode.isTextual()) {
                    return null;
                }

                String username = usernameNode.asText().trim();

                if (username.isBlank()) {
                    return null;
                }

                return "username:" + username.toLowerCase(
                        java.util.Locale.ROOT
                );

            } catch (IOException exception) {
                log.debug(
                        "Unable to extract username from login request"
                );
                return null;
            }
        });
    }
}