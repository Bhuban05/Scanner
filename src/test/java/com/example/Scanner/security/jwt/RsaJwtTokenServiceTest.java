package com.example.Scanner.security.jwt;

import com.example.Scanner.config.JwtKeyConfig;
import com.example.Scanner.config.properties.JwtProperties;
import com.example.Scanner.entity.enums.Role;
import com.example.Scanner.security.UserPrincipal;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit test: no Spring context, keys generated in memory. */
class RsaJwtTokenServiceTest {

    private static KeyPair keys;
    private static KeyPair otherKeys;
    private final JwtKeyConfig config = new JwtKeyConfig();
    private final UserPrincipal alice = new UserPrincipal(1L, "alice", "x", Role.ANALYST, true);

    @BeforeAll
    static void generateKeys() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        keys = gen.generateKeyPair();
        otherKeys = gen.generateKeyPair();
    }

    private RsaJwtTokenService service(KeyPair signing, KeyPair verifying, String issuer) {
        var props = new JwtProperties(null, null, 900_000, 604_800_000, issuer);
        var encoder = config.jwtEncoder((RSAPublicKey) signing.getPublic(), (RSAPrivateKey) signing.getPrivate());
        var decoder = config.jwtDecoder((RSAPublicKey) verifying.getPublic(), props);
        return new RsaJwtTokenService(encoder, decoder, props);
    }

    @Test
    void issuedTokenVerifiesAndCarriesUsername() {
        var jwt = service(keys, keys, "test");
        assertThat(jwt.verify(jwt.issue(alice))).contains("alice");
        assertThat(jwt.expiresInSeconds()).isEqualTo(900);
    }

    @Test
    void tokenIsSignedWithRs256() {
        String token = service(keys, keys, "test").issue(alice);
        String header = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[0]));
        assertThat(header).contains("\"alg\":\"RS256\"");
    }

    @Test
    void tamperedOrGarbageTokensAreRejected() {
        var jwt = service(keys, keys, "test");
        String[] parts = jwt.issue(alice).split("\\.");
        String tampered = parts[0] + "." + parts[1] + "." + (parts[2].startsWith("A") ? "B" : "A") + parts[2].substring(1);
        assertThat(jwt.verify(tampered)).isEmpty();
        assertThat(jwt.verify("not.a.jwt")).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherKeyOrIssuerIsRejected() {
        String foreignKeyToken = service(otherKeys, otherKeys, "test").issue(alice);
        assertThat(service(keys, keys, "test").verify(foreignKeyToken)).isEmpty();

        String foreignIssuerToken = service(keys, keys, "someone-else").issue(alice);
        assertThat(service(keys, keys, "test").verify(foreignIssuerToken)).isEmpty();
    }

    @Test
    void mismatchedKeyPairIsRefusedAtStartup() {
        assertThatThrownBy(() -> config.jwtEncoder((RSAPublicKey) keys.getPublic(), (RSAPrivateKey) otherKeys.getPrivate()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not a matching key pair");
    }
}
