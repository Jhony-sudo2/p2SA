package com.sa.empadronamiento.shared.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Firma la credencial de corta duración con la que este servicio llama a los demás. */
@Component
public class ServiceTokenIssuer {
  private final Key signingKey;
  private final String serviceName;
  private final Duration expiration;

  public ServiceTokenIssuer(
      @Value("${security.jwt.secret-key}") String secretKey,
      @Value("${spring.application.name}") String serviceName,
      @Value("${security.jwt.service-token-expiration:2m}") Duration expiration) {
    this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    this.serviceName = serviceName;
    this.expiration = expiration;
  }

  public String issue() {
    Instant issuedAt = Instant.now();
    return Jwts.builder()
        .claim("type", "SERVICE")
        .setSubject(serviceName)
        .setIssuedAt(Date.from(issuedAt))
        .setExpiration(Date.from(issuedAt.plus(expiration)))
        .signWith(signingKey, SignatureAlgorithm.HS256)
        .compact();
  }
}
