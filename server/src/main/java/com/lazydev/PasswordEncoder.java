package com.lazydev;

import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class PasswordEncoder {
  private static final String ALGORITHM = "AES";
  private static final int KEY_SIZE = 128; // or another multiple of 16 bytes

  public static String encrypt(String plainText) {
    try {
      SecretKey secretKey = new SecretKeySpec("Uw9xxtLxgpDtFqDH".getBytes(), "AES");
      Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
      IvParameterSpec iv = new IvParameterSpec("Uw9xxtLxgpDtFqDH".getBytes());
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
      IvParameterSpec iv = new IvParameterSpec("Uw9xxtLxgpDtFqDH".getBytes());
      SecretKeySpec secretKey = new SecretKeySpec("Uw9xxtLxgpDtFqDH".getBytes(), "AES");

      cipher.init(Cipher.DECRYPT_MODE, secretKey, iv);
      byte[] cipherBytes = Base64.getDecoder().decode(cipherText);
      byte[] decryptedBytes = cipher.doFinal(cipherBytes);

      return new String(decryptedBytes);
    } catch (Exception e) {
      throw new RuntimeException("Error decrypting text: " + e.getMessage(), e);
    }
  }
}
