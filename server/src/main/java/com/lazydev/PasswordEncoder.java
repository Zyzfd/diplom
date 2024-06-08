package com.lazydev;

import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;

public class PasswordEncoder {
  private static final String ALGORITHM = "AES";
  @Value("${SECRET_KEY}")
  private static String SECRETKEY;

  public static String encrypt(String plainText) {
    try {
      SecretKey secretKey = new SecretKeySpec(SECRETKEY.getBytes(), ALGORITHM);
      Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
      IvParameterSpec iv = new IvParameterSpec(SECRETKEY.getBytes());
      cipher.init(Cipher.ENCRYPT_MODE, secretKey, iv);

      byte[] plainBytes = plainText.getBytes();
      byte[] encryptedBytes = cipher.doFinal(plainBytes);

      return Base64.getEncoder().encodeToString(encryptedBytes);
    } catch (Exception e) {
      throw new RuntimeException("Error encrypting text: " + e.getMessage(), e);
    }
  }

  public static String decrypt(String cipherText) {
    try {
      Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
      IvParameterSpec iv = new IvParameterSpec(SECRETKEY.getBytes());
      SecretKeySpec secretKey = new SecretKeySpec(SECRETKEY.getBytes(), ALGORITHM);

      cipher.init(Cipher.DECRYPT_MODE, secretKey, iv);
      byte[] cipherBytes = Base64.getDecoder().decode(cipherText);
      byte[] decryptedBytes = cipher.doFinal(cipherBytes);

      return new String(decryptedBytes);
    } catch (Exception e) {
      throw new RuntimeException("Error decrypting text: " + e.getMessage(), e);
    }
  }
}
