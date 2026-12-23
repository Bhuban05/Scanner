package com.example.Scanner.security.jwt;

import java.util.Optional;

/** Checks access tokens. Only the request filter needs this side. */
public interface AccessTokenVerifier {

    /** The username in the token, or empty if the token is invalid, expired or from another issuer. */
    Optional<String> verify(String token);
}
