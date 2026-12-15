package org.bank.apigateway.security;

import java.security.Principal;

public record GatewayUserPrincipal(
        Long userId,
        String username,
        String role
) implements Principal {

    @Override
    public String getName() {
        return username;
    }
}