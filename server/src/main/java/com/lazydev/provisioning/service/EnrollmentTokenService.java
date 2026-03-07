package com.lazydev.provisioning.service;

import com.lazydev.provisioning.model.EnrollmentToken;
import com.lazydev.provisioning.repository.EnrollmentTokenInvalidException;
import com.lazydev.provisioning.repository.EnrollmentTokenRepository;
import com.lazydev.util.validation.ValidatorUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class EnrollmentTokenService {
  private static final String TOKEN_PREFIX = "token:";
  private static final String TOKEN_FORMAT_PREFIX = "etk.";
  private static final int SECRET_BYTES = 32;
  private static final int DEFAULT_TOKEN_TTL_HOURS = 24;

  private final EnrollmentTokenRepository enrollmentTokenRepository;
  private final ValidatorUtil validatorUtil;
  private final SecureRandom secureRandom = new SecureRandom();

  @Value("${provisioning.enrollment.token-ttl-hours:24}")
  private String tokenTtlHoursRaw;

  public IssuedEnrollmentToken issueSingleUseForGroup(String pcGroupName, Long provisioningJobId) {
    if (!StringUtils.hasText(pcGroupName)) {
      throw new EnrollmentTokenInvalidException("PC group is required to issue enrollment token");
    }

    String secret = generateSecret();
    Date now = new Date();
    int ttlHours = resolveTokenTtlHours();
    Date expiresAt = new Date(now.getTime() + Math.max(ttlHours, 1) * 60L * 60L * 1000L);

    EnrollmentToken token = new EnrollmentToken();
    token.setTokenHash(hashSecret(secret));
    token.setPcGroupName(pcGroupName.trim());
    token.setEnabled(true);
    token.setCreatedAt(now);
    token.setExpiresAt(expiresAt);
    token.setUsedCount(0);
    token.setMaxUses(1);
    token.setConsumedAt(null);
    token.setProvisioningJobId(provisioningJobId);
    validatorUtil.validate(token);
    token = enrollmentTokenRepository.save(token);

    String raw = TOKEN_FORMAT_PREFIX + token.getId() + "." + secret;
    return new IssuedEnrollmentToken(token.getId(), raw, token.getExpiresAt());
  }

  public String resolvePcGroupNameAndConsumeIfToken(String pcGroupOrToken) {
    if (!StringUtils.hasText(pcGroupOrToken)) {
      throw new EnrollmentTokenInvalidException("pcGroup is empty");
    }
    String value = pcGroupOrToken.trim();
    if (!value.startsWith(TOKEN_PREFIX)) {
      return value;
    }

    String rawToken = value.substring(TOKEN_PREFIX.length());
    ParsedToken parsed = parseRawToken(rawToken);

    EnrollmentToken token = enrollmentTokenRepository.findById(parsed.tokenId())
        .orElseThrow(() -> new EnrollmentTokenInvalidException("Enrollment token not found"));

    if (!Boolean.TRUE.equals(token.getEnabled())) {
      throw new EnrollmentTokenInvalidException("Enrollment token is disabled");
    }
    if (token.getExpiresAt().before(new Date())) {
      throw new EnrollmentTokenInvalidException("Enrollment token is expired");
    }
    if (token.getUsedCount() >= token.getMaxUses()) {
      throw new EnrollmentTokenInvalidException("Enrollment token usage limit exceeded");
    }
    if (!matchesToken(token.getTokenHash(), parsed.secret())) {
      throw new EnrollmentTokenInvalidException("Enrollment token is invalid");
    }

    token.setUsedCount(token.getUsedCount() + 1);
    if (token.getUsedCount() >= token.getMaxUses()) {
      token.setEnabled(false);
      token.setConsumedAt(new Date());
    }
    validatorUtil.validate(token);
    enrollmentTokenRepository.save(token);
    return token.getPcGroupName();
  }

  public String withTransportPrefix(String rawToken) {
    return TOKEN_PREFIX + rawToken;
  }

  @Transactional
  public void deleteByProvisioningJobId(Long provisioningJobId) {
    if (provisioningJobId == null) {
      return;
    }
    enrollmentTokenRepository.deleteByProvisioningJobId(provisioningJobId);
  }

  @Transactional
  public void deleteByProvisioningJobIds(List<Long> provisioningJobIds) {
    if (provisioningJobIds == null || provisioningJobIds.isEmpty()) {
      return;
    }
    enrollmentTokenRepository.deleteByProvisioningJobIdIn(provisioningJobIds);
  }

  private String generateSecret() {
    byte[] randomBytes = new byte[SECRET_BYTES];
    secureRandom.nextBytes(randomBytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
  }

  private String hashSecret(String secret) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(secret.getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(hash);
    } catch (Exception e) {
      throw new EnrollmentTokenInvalidException("Failed to hash enrollment token");
    }
  }

  private boolean matchesToken(String expectedHash, String secret) {
    String actualHash = hashSecret(secret);
    byte[] expected = expectedHash.getBytes(StandardCharsets.UTF_8);
    byte[] actual = actualHash.getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(expected, actual);
  }

  private ParsedToken parseRawToken(String rawToken) {
    if (!rawToken.startsWith(TOKEN_FORMAT_PREFIX)) {
      throw new EnrollmentTokenInvalidException("Enrollment token has invalid format");
    }
    String payload = rawToken.substring(TOKEN_FORMAT_PREFIX.length());
    int separatorIndex = payload.indexOf('.');
    if (separatorIndex < 1 || separatorIndex == payload.length() - 1) {
      throw new EnrollmentTokenInvalidException("Enrollment token has invalid format");
    }
    String idPart = payload.substring(0, separatorIndex);
    String secretPart = payload.substring(separatorIndex + 1);
    try {
      Long tokenId = Long.parseLong(idPart);
      if (!StringUtils.hasText(secretPart)) {
        throw new EnrollmentTokenInvalidException("Enrollment token has invalid format");
      }
      return new ParsedToken(tokenId, secretPart);
    } catch (NumberFormatException e) {
      throw new EnrollmentTokenInvalidException("Enrollment token has invalid format");
    }
  }

  private record ParsedToken(Long tokenId, String secret) {
  }

  private int resolveTokenTtlHours() {
    if (!StringUtils.hasText(tokenTtlHoursRaw)) {
      return DEFAULT_TOKEN_TTL_HOURS;
    }
    try {
      return Integer.parseInt(tokenTtlHoursRaw.trim());
    } catch (NumberFormatException e) {
      log.warn("Invalid provisioning.enrollment.token-ttl-hours value [{}], fallback to {}",
          tokenTtlHoursRaw, DEFAULT_TOKEN_TTL_HOURS);
      return DEFAULT_TOKEN_TTL_HOURS;
    }
  }

  public record IssuedEnrollmentToken(Long id, String rawToken, Date expiresAt) {
  }
}
