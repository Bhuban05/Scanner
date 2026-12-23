package com.example.Scanner.security.jwt;

import com.example.Scanner.config.properties.JwtProperties;
import com.example.Scanner.security.UserPrincipal;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * RS256 implementation: signs with the RSA private key, verifies with the RSA public key.
 * Callers depend only on AccessTokenIssuer / AccessTokenVerifier, so the signing method can be
 * changed here without touching them.
 */
@Service
public class RsaJwtTokenService implements AccessTokenIssuer, AccessTokenVerifier {

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration accessTtl;
    private final String issuer;

    public RsaJwtTokenService(JwtEncoder encoder, JwtDecoder decoder, JwtProperties props) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.accessTtl = Duration.ofMillis(props.accessTokenExpiration());
        this.issuer = props.issuer();
    }

    @Override
    public String issue(UserPrincipal user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.username())
                .claim("uid", user.id())
                .claim("role", user.role().name())
                .issuedAt(now)
                .expiresAt(now.plus(accessTtl))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public long expiresInSeconds() {
        return accessTtl.toSeconds();
    }

    @Override
    public Optional<String> verify(String token) {
        try {
            return Optional.ofNullable(decoder.decode(token).getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
