package com.project.scanner.security;

import com.project.scanner.config.SecurityProperties;
import com.project.scanner.entity.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LTEyMzQ1Njc4OTA=";

    private JwtService service(String secret, String issuer) {
        return new JwtService(new SecurityProperties(
                new SecurityProperties.Jwt(secret, 15, 7, issuer),
                new SecurityProperties.Cors(List.of()),
                new SecurityProperties.RateLimit(10, 60)));
    }

    private final UserPrincipal alice = new UserPrincipal(1L, "alice", "x", Role.ANALYST, true);

    @Test
    void issuedTokenValidatesToSameUsername() {
        JwtService jwt = service(SECRET, "test");
        String token = jwt.generateAccessToken(alice);
        assertThat(jwt.validateAndGetUsername(token)).contains("alice");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = service(SECRET, "test");
        String token = jwt.generateAccessToken(alice);
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertThat(jwt.validateAndGetUsername(tampered)).isEmpty();
        assertThat(jwt.validateAndGetUsername("not-a-jwt")).isEmpty();
    }

    @Test
    void tokenFromOtherIssuerOrKeyIsRejected() {
        String token = service(SECRET, "other").generateAccessToken(alice);
        assertThat(service(SECRET, "test").validateAndGetUsername(token)).isEmpty();

        String otherKey = "YW5vdGhlci1zZWNyZXQtYW5vdGhlci1zZWNyZXQtYW5vdGhlci0xMjM0NTY=";
        String token2 = service(otherKey, "test").generateAccessToken(alice);
        assertThat(service(SECRET, "test").validateAndGetUsername(token2)).isEmpty();
    }

    @Test
    void shortSecretIsRefused() {
        assertThatThrownBy(() -> service("c2hvcnQ=", "test")).isInstanceOf(IllegalStateException.class);
    }
}
