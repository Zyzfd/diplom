package com.lazydev.remotedesktop;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsUpdateDto;
import com.lazydev.remotedesktop.service.RemoteDesktopService;
import com.lazydev.util.validation.ValidatorUtil;
import java.util.Date;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RemoteDesktopServiceTest {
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
        new ObjectMapper());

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
        new ObjectMapper());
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
        new ObjectMapper());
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
  void updateSettingsSwitchesFromSshToVnc() {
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
        new ObjectMapper());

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
    assertThat(pc.getRemoteDesktopProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(pc.getRemoteDesktopUsername()).isNull();
    assertThat(pc.getRemoteDesktopDomain()).isNull();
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
}
