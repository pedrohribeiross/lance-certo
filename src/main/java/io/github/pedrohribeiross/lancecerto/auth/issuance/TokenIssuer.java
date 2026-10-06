package io.github.pedrohribeiross.lancecerto.auth.issuance;

import io.github.pedrohribeiross.lancecerto.auth.dto.IssuedToken;
import io.github.pedrohribeiross.lancecerto.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class TokenIssuer {

    private final JwtEncoder encoder;
    private final Clock clock;
    private final Duration ttl;
    private final String issuer;

    public TokenIssuer(
            JwtEncoder encoder,
            Clock clock,
            @Value("${jwt.access-token.ttl}") Duration ttl,
            @Value("${jwt.issuer}") String issuer
    ) {
        this.encoder = encoder;
        this.clock = clock;
        this.ttl = ttl;
        this.issuer = issuer;
    }

    public IssuedToken issue(User user) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(ttl);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("roles", List.of(user.getRole().name()))
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();

        String token = encoder
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();

        return new IssuedToken(token, ttl);
    }
}
