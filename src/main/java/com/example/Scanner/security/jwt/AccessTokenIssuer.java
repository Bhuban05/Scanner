package com.example.Scanner.security.jwt;

import com.example.Scanner.security.UserPrincipal;

/** Creates access tokens. Only the authentication service needs this side. */
public interface AccessTokenIssuer {

    String issue(UserPrincipal user);

    /** Lifetime of an issued token, in seconds (returned to the client as expiresIn). */
    long expiresInSeconds();
}
