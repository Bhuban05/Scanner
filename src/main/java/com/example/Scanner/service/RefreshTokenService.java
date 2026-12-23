package com.example.Scanner.service;

import com.example.Scanner.entity.RefreshToken;
import com.example.Scanner.entity.User;

import java.util.Optional;

/** Opaque refresh tokens: creation, lookup and revocation. */
public interface RefreshTokenService {

    /** Creates a token for the user and returns the raw value, which is shown to the client once. */
    String issue(User user);

    /** Looks a raw token up, whatever its state (revoked or expired tokens included). */
    Optional<RefreshToken> find(String rawToken);

    void revoke(RefreshToken token);

    void revokeAll(User user);
}
