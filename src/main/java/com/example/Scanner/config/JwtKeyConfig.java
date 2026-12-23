package com.example.Scanner.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.example.Scanner.config.properties.JwtProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * Loads the RSA key pair and creates the RS256 JWT encoder (private key) and decoder (public key).
 */
@Configuration
public class JwtKeyConfig {

    @Bean
    public RSAPublicKey jwtPublicKey(JwtProperties props) {
        return read(props.publicKey(), "public", in -> RsaKeyConverters.x509().convert(in));
    }

    @Bean
    public RSAPrivateKey jwtPrivateKey(JwtProperties props) {
        return read(props.privateKey(), "private", in -> RsaKeyConverters.pkcs8().convert(in));
    }

    /** Signs tokens with the private key. */
    @Bean
    public JwtEncoder jwtEncoder(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        if (!publicKey.getModulus().equals(privateKey.getModulus())) {
            throw new IllegalStateException("app.jwt.public-key and app.jwt.private-key are not a matching key pair");
        }
        if (publicKey.getModulus().bitLength() < 2048) {
            throw new IllegalStateException("JWT RSA key must be at least 2048 bits");
        }
        RSAKey jwk = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID("scanner-rs256").build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    /** Verifies tokens with the public key: RS256 only, signature, expiry and issuer. */
    @Bean
    public JwtDecoder jwtDecoder(RSAPublicKey publicKey, JwtProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.issuer())));
        return decoder;
    }

    private interface PemReader<T> {
        T read(InputStream in);
    }

    private static <T> T read(Resource resource, String which, PemReader<T> reader) {
        if (resource == null || !resource.exists()) {
            throw new IllegalStateException("JWT " + which + " key not found. Set app.jwt." + which
                    + "-key (e.g. classpath:keys/" + which + ".pem)");
        }
        try (InputStream in = resource.getInputStream()) {
            return reader.read(in);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not read JWT " + which + " key from " + resource, e);
        }
    }
}
