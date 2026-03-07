package com.lazydev.provisioning.service;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SecretCryptoService {
  private static final String ALGORITHM = "AES";
  private static final String TRANSFORMATION = "AES/GCM/NoPadding";
  private static final int IV_LENGTH_BYTES = 12;
  private static final int TAG_LENGTH_BITS = 128;

  private final String secret;
  private SecretKeySpec keySpec;
  private final SecureRandom random = new SecureRandom();

  public SecretCryptoService(
      @Value("${provisioning.crypto.secret:change-this-provisioning-secret}") String secret) {
    this.secret = secret;
  }

  @PostConstruct
  public void init() {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(secret.getBytes(StandardCharsets.UTF_8));
      this.keySpec = new SecretKeySpec(Arrays.copyOf(hash, 16), ALGORITHM);
    } catch (Exception e) {
      throw new ProvisioningException("Failed to initialize provisioning secret crypto", e);
    }
  }

  public String encrypt(String plainText) {
    try {
      byte[] iv = new byte[IV_LENGTH_BYTES];
      random.nextBytes(iv);
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.ENCRYPT_MODE, keySpec,
          new GCMParameterSpec(TAG_LENGTH_BITS, iv));
      byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(iv) + ":"
          + Base64.getEncoder().encodeToString(encrypted);
    } catch (Exception e) {
      throw new ProvisioningException("Failed to encrypt secret", e);
    }
  }

  public String decrypt(String cipherText) {
    try {
      String[] parts = cipherText.split(":", 2);
      if (parts.length != 2) {
        throw new ProvisioningException("Encrypted secret has invalid format");
      }
      byte[] iv = Base64.getDecoder().decode(parts[0]);
      byte[] encrypted = Base64.getDecoder().decode(parts[1]);
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.DECRYPT_MODE, keySpec,
          new GCMParameterSpec(TAG_LENGTH_BITS, iv));
      byte[] decrypted = cipher.doFinal(encrypted);
      return new String(decrypted, StandardCharsets.UTF_8);
    } catch (ProvisioningException e) {
      throw e;
    } catch (Exception e) {
      throw new ProvisioningException("Failed to decrypt secret", e);
    }
  }
}
