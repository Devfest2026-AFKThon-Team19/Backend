package com.lapis0875.api.security;

/** Principal placed in the SecurityContext by {@link JwtAuthFilter}. */
public record AuthenticatedUser(Long id, String email) {
}
