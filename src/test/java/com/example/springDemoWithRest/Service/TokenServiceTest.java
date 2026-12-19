package com.example.springDemoWithRest.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/**
 * Unit test: the JwtEncoder is faked, so we only check WHAT TokenService asks it to sign.
 * (The real encode/decode round trip is in Security/JwtRoundTripTest.)
 */
@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private JwtEncoder encoder;

    @InjectMocks
    private TokenService tokenService;

    @Captor
    private ArgumentCaptor<JwtEncoderParameters> parametersCaptor;

    @Test
    void generateToken_putsSubjectScopeIssuerAndOneHourExpiryIntoClaims() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "skyler@gmail.com", null,
                List.of(new SimpleGrantedAuthority("ADMIN"), new SimpleGrantedAuthority("USER")));

        Jwt fakeJwt = Jwt.withTokenValue("fake.jwt.value")
                .header("alg", "RS256")
                .subject("skyler@gmail.com")
                .build();
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(fakeJwt);

        String token = tokenService.generateToken(auth);

        assertThat(token).isEqualTo("fake.jwt.value");

        verify(encoder).encode(parametersCaptor.capture());
        JwtClaimsSet claims = parametersCaptor.getValue().getClaims();

        assertThat(claims.getSubject()).isEqualTo("skyler@gmail.com");
        assertThat(claims.getClaimAsString("scope")).isEqualTo("ADMIN USER");
        assertThat(claims.getClaimAsString("iss")).isEqualTo("self");
        assertThat(Duration.between(claims.getIssuedAt(), claims.getExpiresAt()))
                .isEqualTo(Duration.ofHours(1));
    }
}
