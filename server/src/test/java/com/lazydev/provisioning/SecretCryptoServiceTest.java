package com.lazydev.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.provisioning.service.SecretCryptoService;
import org.junit.jupiter.api.Test;

class SecretCryptoServiceTest {
  @Test
  void encryptDecryptRoundTrip() {
    SecretCryptoService cryptoService = new SecretCryptoService("provisioning-test-secret");
    cryptoService.init();

    String encrypted = cryptoService.encrypt("my-private-key");
    String decrypted = cryptoService.decrypt(encrypted);

    assertThat(encrypted).isNotEqualTo("my-private-key");
    assertThat(decrypted).isEqualTo("my-private-key");
  }
}
