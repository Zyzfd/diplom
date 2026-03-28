package com.lazydev.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.auth.model.AuthSessionDto;
import com.lazydev.auth.model.AuthenticatedUser;
import com.lazydev.user.model.User;
import com.lazydev.user.model.UserResponseDto;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthTokenService {
  private final ObjectMapper objectMapper;

  @Value("${auth.token.secret:change-this-auth-token-secret}")
  private String tokenSecret;

  @Value("${auth.token.ttl-hours:12}")
  private long tokenTtlHours;

  public AuthSessionDto issueSession(User user) {
    Instant expiresAt = Instant.now().plus(tokenTtlHours, ChronoUnit.HOURS);
    return new AuthSessionDto(
        UserResponseDto.from(user),
        issueToken(user, expiresAt),
        expiresAt);
  }

  public String issueToken(User user) {
    return issueToken(user, Instant.now().plus(tokenTtlHours, ChronoUnit.HOURS));
  }

  public AuthenticatedUser verifyToken(String token) {
    if (!StringUtils.hasText(token)) {
      throw new IllegalArgumentException("Authentication token is missing");
    }
    String[] parts = token.split("\\.");
    if (parts.length != 2) {
      throw new IllegalArgumentException("Authentication token format is invalid");
    }
    String payloadPart = parts[0];
    String expectedSignature = sign(payloadPart);
    if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8),
        parts[1].getBytes(StandardCharsets.UTF_8))) {
      throw new IllegalArgumentException("Authentication token signature is invalid");
    }
    try {
      byte[] payloadBytes = Base64.getUrlDecoder().decode(payloadPart);
      TokenPayload payload = objectMapper.readValue(payloadBytes, TokenPayload.class);
      if (payload.exp() <= Instant.now().getEpochSecond()) {
        throw new IllegalArgumentException("Authentication token expired");
      }
      return new AuthenticatedUser(payload.userId(), payload.login(), payload.email());
    } catch (IllegalArgumentException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalArgumentException("Authentication token payload is invalid", e);
    }
  }

  private String issueToken(User user, Instant expiresAt) {
    try {
      TokenPayload payload = new TokenPayload(
          user.getId(),
          user.getLogin(),
          user.getEmail(),
          expiresAt.getEpochSecond());
      String encodedPayload = Base64.getUrlEncoder().withoutPadding()
          .encodeToString(objectMapper.writeValueAsBytes(payload));
      return encodedPayload + "." + sign(encodedPayload);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to issue authentication token", e);
    }
  }

  private String sign(String payload) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(tokenSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return Base64.getUrlEncoder().withoutPadding()
          .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException("Failed to sign authentication token", e);
    }
  }

  private record TokenPayload(Long userId, String login, String email, long exp) {
  }
}
