package com.lazydev.user.service;

import com.lazydev.user.model.User;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Log4j2
public class UserPasswordService {
  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  @Value("${auth.user-password-legacy-secret:}")
  private String legacySecret;

  public String hash(String rawPassword) {
    return passwordEncoder.encode(rawPassword);
  }

  public boolean matches(User user, String rawPassword) {
    return matches(user.getPassword(), rawPassword);
  }

  public boolean upgradeLegacyPassword(User user, String rawPassword) {
    if (!StringUtils.hasText(user.getPassword()) || isBcryptHash(user.getPassword())) {
      return false;
    }
    if (!matches(user.getPassword(), rawPassword)) {
      return false;
    }
    user.setPassword(hash(rawPassword));
    return true;
  }

  private boolean matches(String storedPassword, String rawPassword) {
    if (!StringUtils.hasText(storedPassword) || !StringUtils.hasText(rawPassword)) {
      return false;
    }
    if (isBcryptHash(storedPassword)) {
      return passwordEncoder.matches(rawPassword, storedPassword);
    }
    return Objects.equals(decryptLegacy(storedPassword), rawPassword);
  }

  private boolean isBcryptHash(String passwordHash) {
    return StringUtils.hasText(passwordHash) && passwordHash.startsWith("$2");
  }

  private String decryptLegacy(String encryptedPassword) {
    if (!StringUtils.hasText(legacySecret)) {
      log.warn("Legacy user password secret is not configured; legacy passwords cannot be verified");
      return null;
    }
    try {
      Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5PADDING");
      SecretKeySpec keySpec = new SecretKeySpec(legacySecret.getBytes(StandardCharsets.UTF_8),
          "AES");
      IvParameterSpec iv = new IvParameterSpec(legacySecret.getBytes(StandardCharsets.UTF_8));
      cipher.init(Cipher.DECRYPT_MODE, keySpec, iv);
      return new String(cipher.doFinal(Base64.getDecoder().decode(encryptedPassword)),
          StandardCharsets.UTF_8);
    } catch (Exception e) {
      log.warn("Failed to verify legacy user password hash", e);
      return null;
    }
  }
}
