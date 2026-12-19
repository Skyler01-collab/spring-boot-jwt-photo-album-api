package com.example.springDemoWithRest.Security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.example.springDemoWithRest.Service.TokenService;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

/**
 * No Spring context and no mocks: real RSA key, real encoder, real decoder.
 * This is the most valuable test in a JWT project: "can a token we sign be verified,
 * and are bad tokens rejected?"
 */
class JwtRoundTripTest {

    private RSAKey rsaKey;
    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private TokenService tokenService;

    @BeforeEach
    void setUp() throws Exception {
        rsaKey = Jwks.generateRsa();
        encoder = encoderFor(rsaKey);
        decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
        tokenService = new TokenService(encoder);
    }

    private static JwtEncoder encoderFor(RSAKey key) {
        JWKSet jwkSet = new JWKSet(key);
        JWKSource<SecurityContext> source = (selector, ctx) -> selector.select(jwkSet);
        return new NimbusJwtEncoder(source);
    }

    private Authentication skyler() {
        return new UsernamePasswordAuthenticationToken(
                "skyler@gmail.com", null, List.of(new SimpleGrantedAuthority("USER")));
    }

    @Test
    void generatedToken_canBeDecoded_andCarriesSubjectAndScope() {
        String token = tokenService.generateToken(skyler());

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("skyler@gmail.com");
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("USER");
        assertThat(jwt.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void expiredToken_isRejected() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("self")
                .issuedAt(now.minus(2, ChronoUnit.HOURS))
                .expiresAt(now.minus(1, ChronoUnit.HOURS))
                .subject("skyler@gmail.com")
                .claim("scope", "USER")
                .build();
        String expired = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        assertThatThrownBy(() -> decoder.decode(expired)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedToken_isRejected() {
        String token = tokenService.generateToken(skyler());
        String[] parts = token.split("\\.");
        char original = parts[2].charAt(10);
        char replacement = original == 'A' ? 'B' : 'A';
        String badSignature = parts[2].substring(0, 10) + replacement + parts[2].substring(11);
        String tampered = parts[0] + "." + parts[1] + "." + badSignature;

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithADifferentKey_isRejected() {
        TokenService attacker = new TokenService(encoderFor(Jwks.generateRsa()));
        String forged = attacker.generateToken(skyler());

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void garbageString_isRejected() {
        assertThatThrownBy(() -> decoder.decode("not.a.jwt")).isInstanceOf(JwtException.class);
    }
}
