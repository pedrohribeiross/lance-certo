package io.github.pedrohribeiross.lancecerto.auth.issuance;


import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import io.github.pedrohribeiross.lancecerto.auth.dto.IssuedToken;
import io.github.pedrohribeiross.lancecerto.support.fixtures.Users;
import io.github.pedrohribeiross.lancecerto.support.security.TestKeys;
import io.github.pedrohribeiross.lancecerto.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TokenIssuerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Duration TTL = Duration.ofHours(1);
    private static final String ISSUER = "lancecerto";

    private TokenIssuer tokenIssuer;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);

        RSAKey rsaKey = new RSAKey.Builder(TestKeys.APP_PUBLIC)
                .privateKey(TestKeys.APP_PRIVATE)
                .build();
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));

        tokenIssuer = new TokenIssuer(encoder, fixedClock, TTL, ISSUER);

        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(fixedClock);

        NimbusJwtDecoder nimbusDecoder = NimbusJwtDecoder.withPublicKey(TestKeys.APP_PUBLIC).build();
        nimbusDecoder.setJwtValidator(timestampValidator);
        decoder = nimbusDecoder;
    }

    @Test
    @DisplayName("Should issue a token with the expected claims when given a bidder")
    void shouldIssueTokenWithExpectedClaimsWhenGivenBidder() {
        UUID userId = UUID.fromString("11111111-2222-3333-4444-555555555555");
        User user = Users.bidder("john.doe@email.com");
        ReflectionTestUtils.setField(user, "id", userId);

        IssuedToken issued = tokenIssuer.issue(user);
        Jwt jwt = decoder.decode(issued.value());

        assertThat(jwt.getSubject()).isEqualTo(userId.toString());

        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("BIDDER");

        assertThat(jwt.getClaimAsString("iss")).isEqualTo(ISSUER);

        assertThat(jwt.getIssuedAt()).isEqualTo(NOW);
        assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plus(TTL));

        assertThat(jwt.getClaims()).doesNotContainKey("qualificationStatus");

        assertThat(issued.expiresIn()).isEqualTo(TTL);
    }
}