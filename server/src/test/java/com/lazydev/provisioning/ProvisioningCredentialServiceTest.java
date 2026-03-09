package com.lazydev.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningCredentialAuthType;
import com.lazydev.provisioning.model.ProvisioningCredentialCreateDto;
import com.lazydev.provisioning.model.ProvisioningCredentialDto;
import com.lazydev.provisioning.repository.ProvisioningCredentialRepository;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.util.validation.ValidatorUtil;
import java.lang.reflect.Proxy;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ProvisioningCredentialServiceTest {
  @Test
  void createAcceptsPasswordCredential() {
    ProvisioningCredentialDto created = createCredential(ProvisioningCredentialAuthType.SSH_PASSWORD,
        "linux-password", "secret-password");

    assertThat(created.getId()).isEqualTo(1L);
    assertThat(created.getAuthType()).isEqualTo(ProvisioningCredentialAuthType.SSH_PASSWORD);
    assertThat(created.getName()).isEqualTo("linux-password");
  }

  @Test
  void createAcceptsPrivateKeyCredential() {
    ProvisioningCredentialDto created = createCredential(
        ProvisioningCredentialAuthType.SSH_PRIVATE_KEY,
        "linux-key",
        "-----BEGIN OPENSSH PRIVATE KEY-----\nabc\n-----END OPENSSH PRIVATE KEY-----");

    assertThat(created.getId()).isEqualTo(1L);
    assertThat(created.getAuthType()).isEqualTo(ProvisioningCredentialAuthType.SSH_PRIVATE_KEY);
    assertThat(created.getName()).isEqualTo("linux-key");
  }

  private ProvisioningCredentialDto createCredential(ProvisioningCredentialAuthType authType,
      String name, String secret) {
    SecretCryptoService secretCryptoService = new SecretCryptoService("provisioning-test-secret");
    secretCryptoService.init();

    ProvisioningCredentialRepository credentialRepository = credentialRepositoryStub(name);
    ProvisioningCredentialService service = new ProvisioningCredentialService(
        credentialRepository,
        null,
        secretCryptoService,
        null,
        new ValidatorUtil());

    ProvisioningCredentialCreateDto request = new ProvisioningCredentialCreateDto();
    request.setName(name);
    request.setUsername("root");
    request.setAuthType(authType);
    request.setSecret(secret);

    return service.create(request);
  }

  private ProvisioningCredentialRepository credentialRepositoryStub(String expectedName) {
    return (ProvisioningCredentialRepository) Proxy.newProxyInstance(
        ProvisioningCredentialRepository.class.getClassLoader(),
        new Class<?>[] { ProvisioningCredentialRepository.class },
        (proxy, method, args) -> {
          if ("findByNameIgnoreCase".equals(method.getName())) {
            return Optional.empty();
          }
          if ("save".equals(method.getName())) {
            ProvisioningCredential credential = (ProvisioningCredential) args[0];
            assertThat(credential.getName()).isEqualTo(expectedName);
            assertThat(credential.getEncryptedSecret()).isNotBlank();
            ReflectionTestUtils.setField(credential, "id", 1L);
            return credential;
          }
          if ("equals".equals(method.getName())) {
            return proxy == args[0];
          }
          if ("hashCode".equals(method.getName())) {
            return System.identityHashCode(proxy);
          }
          if ("toString".equals(method.getName())) {
            return "ProvisioningCredentialRepositoryStub";
          }
          throw new UnsupportedOperationException(method.getName());
        });
  }
}
