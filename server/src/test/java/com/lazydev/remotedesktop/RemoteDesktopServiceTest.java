package com.lazydev.remotedesktop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningCredentialAuthType;
import com.lazydev.provisioning.repository.ProvisioningCredentialRepository;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupResultDto;
import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsUpdateDto;
import com.lazydev.remotedesktop.service.RemoteDesktopService;
import com.lazydev.util.validation.ValidatorUtil;
import java.util.Date;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

class RemoteDesktopServiceTest {
  @Test
  void springAutowiredConstructorIncludesProvisioningCredentialService() {
    var constructors = Arrays.asList(RemoteDesktopService.class.getDeclaredConstructors());

    assertThat(constructors)
        .anyMatch(constructor -> constructor.isAnnotationPresent(Autowired.class)
            && Arrays.asList(constructor.getParameterTypes()).contains(ProvisioningCredentialService.class));
  }

  @Test
  void getSettingsDefaultsToVncForLinuxPc() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 10L);
    pc.setIp("192.168.1.20");
    pc.setOs("Arch Linux");
    pc.setRemoteDesktopEnabled(false);

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        null,
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());

    RemoteDesktopSettingsDto settings = service.getSettings(10L);

    assertThat(settings.getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(settings.getResolvedHost()).isEqualTo("192.168.1.20");
    assertThat(settings.getPort()).isEqualTo(5900);
    assertThat(settings.getEnabled()).isFalse();
  }

  @Test
  void createLaunchReturnsGuacamoleUrlForWindowsPc() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 11L);
    pc.setName("Workstation");
    pc.setIp("10.0.0.15");
    pc.setOs("Windows 11 Pro");
    pc.setRemoteDesktopEnabled(true);
    pc.setRemoteDesktopPort(3389);
    pc.setRemoteDesktopUsername("Administrator");
    pc.setRemoteDesktopEncryptedPassword(cryptoService.encrypt("secret-password"));

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        null,
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());
    ReflectionTestUtils.setField(service, "enabled", true);
    ReflectionTestUtils.setField(service, "jsonSecretKey", "00112233445566778899aabbccddeeff");
    ReflectionTestUtils.setField(service, "sessionTtlSec", 180L);

    RemoteDesktopLaunchDto launch = service.createLaunch(11L);

    assertThat(launch.getProtocol()).isEqualTo(RemoteDesktopProtocol.RDP);
    assertThat(launch.getLaunchUrl()).startsWith("/guacamole/?data=");
    assertThat(launch.getAuthData()).isNotBlank();
    assertThat(launch.getExpiresAt()).isAfter(new java.util.Date());
  }

  @Test
  void createLaunchReturnsSshProtocolWhenConfigured() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 12L);
    pc.setName("Server");
    pc.setIp("10.0.0.25");
    pc.setOs("Debian Linux");
    pc.setRemoteDesktopEnabled(true);
    pc.setRemoteDesktopProtocol(RemoteDesktopProtocol.SSH);
    pc.setRemoteDesktopPort(22);
    pc.setRemoteDesktopUsername("root");
    pc.setRemoteDesktopEncryptedPassword(cryptoService.encrypt("ssh-password"));

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        null,
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());
    ReflectionTestUtils.setField(service, "enabled", true);
    ReflectionTestUtils.setField(service, "jsonSecretKey", "00112233445566778899aabbccddeeff");
    ReflectionTestUtils.setField(service, "sessionTtlSec", 180L);

    RemoteDesktopLaunchDto launch = service.createLaunch(12L);

    assertThat(launch.getProtocol()).isEqualTo(RemoteDesktopProtocol.SSH);
    assertThat(launch.getLaunchUrl()).startsWith("/guacamole/?data=");
    assertThat(launch.getAuthData()).isNotBlank();
    assertThat(launch.getExpiresAt()).isAfter(new java.util.Date());
  }

  @Test
  void updateSettingsSwitchesFromSshToVncWithoutDroppingSshProfile() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 13L);
    pc.setName("Notebook");
    pc.setIp("192.168.0.50");
    pc.setMac("AA:BB:CC:DD:EE:FF");
    pc.setOs("Arch Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));
    pc.setRemoteDesktopEnabled(true);
    pc.setRemoteDesktopProtocol(RemoteDesktopProtocol.SSH);
    pc.setRemoteDesktopPort(22);
    pc.setRemoteDesktopUsername("root");
    pc.setRemoteDesktopEncryptedPassword(cryptoService.encrypt("ssh-password"));

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());

    RemoteDesktopSettingsUpdateDto request = new RemoteDesktopSettingsUpdateDto();
    request.setEnabled(true);
    request.setProtocol(RemoteDesktopProtocol.VNC);
    request.setHost("192.168.0.50");
    request.setPort(5901);
    request.setPassword("vnc-password");
    request.setReadOnly(true);
    request.setClearPassword(false);

    RemoteDesktopSettingsDto settings = service.updateSettings(13L, request);

    assertThat(settings.getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(settings.getPort()).isEqualTo(5901);
    assertThat(settings.getUsername()).isNull();
    assertThat(settings.getDomain()).isNull();
    assertThat(settings.getReadOnly()).isTrue();
    assertThat(settings.getVnc().getPort()).isEqualTo(5901);
    assertThat(settings.getVnc().getReadOnly()).isTrue();
    assertThat(settings.getVnc().getHasPassword()).isTrue();
    assertThat(settings.getSsh().getUsername()).isEqualTo("root");
    assertThat(settings.getSsh().getHasPassword()).isTrue();
    assertThat(pc.getRemoteDesktopProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(pc.getRemoteDesktopUsername()).isNull();
    assertThat(pc.getRemoteDesktopDomain()).isNull();
    assertThat(pc.getRemoteDesktopSshUsername()).isEqualTo("root");
    assertThat(pc.getRemoteDesktopSshEncryptedPassword()).isNotBlank();
  }

  @Test
  void updateSettingsKeepsStoredSshPasswordWhenFieldIsEmpty() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 16L);
    pc.setName("Linux SSH");
    pc.setIp("192.168.0.77");
    pc.setMac("AA:BB:CC:DD:EE:77");
    pc.setOs("Arch Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));
    pc.setRemoteDesktopEnabled(true);
    pc.setRemoteDesktopProtocol(RemoteDesktopProtocol.SSH);
    pc.setRemoteDesktopPort(22);
    pc.setRemoteDesktopUsername("root");
    String encryptedPassword = cryptoService.encrypt("ssh-password");
    pc.setRemoteDesktopEncryptedPassword(encryptedPassword);

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());

    RemoteDesktopSettingsUpdateDto request = new RemoteDesktopSettingsUpdateDto();
    request.setEnabled(true);
    request.setProtocol(RemoteDesktopProtocol.SSH);
    request.setHost("192.168.0.77");
    request.setPort(22);
    request.setUsername("admin");
    request.setPassword(null);
    request.setClearPassword(false);

    RemoteDesktopSettingsDto settings = service.updateSettings(16L, request);

    assertThat(settings.getProtocol()).isEqualTo(RemoteDesktopProtocol.SSH);
    assertThat(settings.getUsername()).isEqualTo("admin");
    assertThat(settings.getHasPassword()).isTrue();
    assertThat(pc.getRemoteDesktopEncryptedPassword()).isEqualTo(encryptedPassword);
  }

  @Test
  void autoConfigureWindowsRdpExecutesCommandAndSavesProfile() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 14L);
    pc.setName("WinHost");
    pc.setIp("10.0.0.44");
    pc.setMac("AA:BB:CC:DD:EE:11");
    pc.setOs("Windows Server 2025");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));

    AtomicReference<String> commandRef = new AtomicReference<>();
    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Starting automatic RDP setup\\nAutomatic RDP setup finished\"}",
            commandRef));

    RemoteDesktopAutoSetupRequestDto request = new RemoteDesktopAutoSetupRequestDto();
    request.setUsername("Administrator");
    request.setPassword("secret-password");

    RemoteDesktopAutoSetupResultDto result = service.autoConfigure(14L, request);

    assertThat(result.getProtocol()).isEqualTo(RemoteDesktopProtocol.RDP);
    assertThat(result.getSettings().getEnabled()).isTrue();
    assertThat(result.getSettings().getProtocol()).isEqualTo(RemoteDesktopProtocol.RDP);
    assertThat(result.getSettings().getUsername()).isEqualTo("Administrator");
    assertThat(result.getSettings().getHasPassword()).isTrue();
    assertThat(commandRef.get()).startsWith("powershell.exe ");
  }

  @Test
  void autoConfigureLinuxVncGeneratesPasswordWhenMissing() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 15L);
    pc.setName("LinuxHost");
    pc.setIp("10.0.0.55");
    pc.setMac("AA:BB:CC:DD:EE:22");
    pc.setOs("Arch Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));

    AtomicReference<String> commandRef = new AtomicReference<>();
    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Starting x11vnc setup\\nAutomatic x11vnc setup finished on port 5900\"}",
            commandRef));

    RemoteDesktopAutoSetupRequestDto request = new RemoteDesktopAutoSetupRequestDto();
    request.setReadOnly(true);

    RemoteDesktopAutoSetupResultDto result = service.autoConfigure(15L, request);

    assertThat(result.getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(result.getSettings().getEnabled()).isTrue();
    assertThat(result.getSettings().getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(result.getSettings().getHasPassword()).isTrue();
    assertThat(result.getSettings().getReadOnly()).isTrue();
    assertThat(result.getMessage()).contains("новым паролем");
    assertThat(commandRef.get()).contains("x11vnc").contains("systemctl enable --now x11vnc.service");
  }

  @Test
  void autoConfigureLinuxVncResetsStaleSshPortToDefaultVncPort() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 17L);
    pc.setName("CalculateHost");
    pc.setIp("10.0.0.77");
    pc.setMac("AA:BB:CC:DD:EE:33");
    pc.setOs("Calculate Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));
    pc.setRemoteDesktopProtocol(RemoteDesktopProtocol.SSH);
    pc.setRemoteDesktopPort(22);
    pc.setRemoteDesktopUsername("student");
    pc.setRemoteDesktopEncryptedPassword(cryptoService.encrypt("ssh-password"));
    pc.setRemoteDesktopVncEnabled(true);
    pc.setRemoteDesktopVncHost("10.0.0.77");
    pc.setRemoteDesktopVncPort(22);
    pc.setRemoteDesktopVncEncryptedPassword(cryptoService.encrypt("old-vnc-password"));

    AtomicReference<String> commandRef = new AtomicReference<>();
    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Starting x11vnc setup\\nAutomatic x11vnc setup finished on port 5900\"}",
            commandRef));

    RemoteDesktopAutoSetupRequestDto request = new RemoteDesktopAutoSetupRequestDto();
    request.setPort(22);

    RemoteDesktopAutoSetupResultDto result = service.autoConfigure(17L, request);

    assertThat(result.getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(result.getSettings().getPort()).isEqualTo(5900);
    assertThat(result.getSettings().getVnc().getPort()).isEqualTo(5900);
    assertThat(pc.getRemoteDesktopVncPort()).isEqualTo(5900);
    assertThat(commandRef.get()).contains("x11vnc");
  }

  @Test
  void autoConfigureLinuxVncFailsWhenSuccessMarkerIsMissing() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 18L);
    pc.setName("BrokenCalculate");
    pc.setIp("10.0.0.88");
    pc.setMac("AA:BB:CC:DD:EE:44");
    pc.setOs("Calculate Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Failed to install net-misc/x11vnc on Calculate Linux\"}",
            new AtomicReference<>()));

    assertThatThrownBy(() -> service.autoConfigure(18L, new RemoteDesktopAutoSetupRequestDto()))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Failed to install net-misc/x11vnc");

    assertThat(pc.getRemoteDesktopVncEnabled()).isNull();
    assertThat(pc.getRemoteDesktopVncPort()).isNull();
  }

  @Test
  void createLaunchUsesSharedProvisioningCredentialForSsh() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    ProvisioningCredential credential = new ProvisioningCredential();
    ReflectionTestUtils.setField(credential, "id", 77L);
    credential.setName("Shared SSH");
    credential.setUsername("student");
    credential.setAuthType(ProvisioningCredentialAuthType.SSH_PASSWORD);
    credential.setEncryptedSecret(cryptoService.encrypt("shared-password"));
    credential.setEnabled(true);
    credential.setCreatedAt(new Date());
    credential.setUpdatedAt(new Date());
    ProvisioningCredentialService credentialService =
        provisioningCredentialServiceReturning(credential, cryptoService);

    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", 19L);
    pc.setName("SharedHost");
    pc.setIp("10.0.0.90");
    pc.setMac("AA:BB:CC:DD:EE:55");
    pc.setOs("Debian Linux");
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));

    RemoteDesktopService service = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        credentialService,
        cryptoService,
        new ObjectMapper(),
        noopClientRequestService());

    RemoteDesktopSettingsUpdateDto request = new RemoteDesktopSettingsUpdateDto();
    request.setEnabled(true);
    request.setProtocol(RemoteDesktopProtocol.SSH);
    request.setHost("10.0.0.90");
    request.setPort(22);
    request.setCredentialId(77L);
    request.setClearPassword(false);

    RemoteDesktopSettingsDto settings = service.updateSettings(19L, request);

    assertThat(settings.getSsh().getCredentialId()).isEqualTo(77L);
    assertThat(settings.getSsh().getCredentialName()).isEqualTo("Shared SSH");
    assertThat(settings.getSsh().getUsername()).isEqualTo("student");
    assertThat(settings.getSsh().getHasPassword()).isTrue();
    assertThat(pc.getRemoteDesktopSshCredentialId()).isEqualTo(77L);
    assertThat(pc.getRemoteDesktopSshEncryptedPassword()).isNull();

    ReflectionTestUtils.setField(service, "enabled", true);
    ReflectionTestUtils.setField(service, "jsonSecretKey", "00112233445566778899aabbccddeeff");
    ReflectionTestUtils.setField(service, "sessionTtlSec", 180L);

    RemoteDesktopLaunchDto launch = service.createLaunch(19L);

    assertThat(launch.getProtocol()).isEqualTo(RemoteDesktopProtocol.SSH);
    assertThat(launch.getAuthData()).isNotBlank();
  }

  private PCService pcServiceReturning(PC pc) {
    return new PCService(null, null, null, null, null, null, null, null) {
      @Override
      public PC findById(Long id) {
        return pc;
      }
    };
  }

  private PCRepository savingPcRepository() {
    return (PCRepository) Proxy.newProxyInstance(
        PCRepository.class.getClassLoader(),
        new Class<?>[] {PCRepository.class},
        (proxy, method, args) -> {
          if ("save".equals(method.getName()) && args != null && args.length == 1) {
            return args[0];
          }
          if ("saveAndFlush".equals(method.getName()) && args != null && args.length == 1) {
            return args[0];
          }
          if ("toString".equals(method.getName())) {
            return "savingPcRepository";
          }
          if ("hashCode".equals(method.getName())) {
            return System.identityHashCode(proxy);
          }
          if ("equals".equals(method.getName()) && args != null && args.length == 1) {
            return proxy == args[0];
          }
          throw new UnsupportedOperationException(method.getName());
        });
  }

  private PCClientRequestService noopClientRequestService() {
    return clientRequestServiceReturning("{\"result\":\"ok\"}", new AtomicReference<>());
  }

  private ProvisioningCredentialService provisioningCredentialServiceReturning(
      ProvisioningCredential credential,
      SecretCryptoService cryptoService) {
    ProvisioningCredentialRepository repository =
        (ProvisioningCredentialRepository) Proxy.newProxyInstance(
            ProvisioningCredentialRepository.class.getClassLoader(),
            new Class<?>[] {ProvisioningCredentialRepository.class},
            (proxy, method, args) -> {
              if ("findById".equals(method.getName())) {
                return java.util.Objects.equals(credential.getId(), args[0])
                    ? java.util.Optional.of(credential)
                    : java.util.Optional.empty();
              }
              if ("toString".equals(method.getName())) {
                return "ProvisioningCredentialRepositoryStub";
              }
              if ("hashCode".equals(method.getName())) {
                return System.identityHashCode(proxy);
              }
              if ("equals".equals(method.getName()) && args != null && args.length == 1) {
                return proxy == args[0];
              }
              throw new UnsupportedOperationException(method.getName());
            });

    return new ProvisioningCredentialService(
        repository,
        null,
        null,
        cryptoService,
        null,
        new ValidatorUtil());
  }

  private PCClientRequestService clientRequestServiceReturning(String response,
      AtomicReference<String> commandRef) {
    return new PCClientRequestService(null, null, null) {
      @Override
      public String executeCommand(PC pc, String command, Long userId) {
        commandRef.set(command);
        return response;
      }
    };
  }
}
