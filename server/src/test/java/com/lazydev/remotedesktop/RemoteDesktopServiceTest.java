package com.lazydev.remotedesktop;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto;
import com.lazydev.remotedesktop.service.RemoteDesktopService;
import com.lazydev.util.validation.ValidatorUtil;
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

  private PCService pcServiceReturning(PC pc) {
    return new PCService(null, null, null, null, null, null, null) {
      @Override
      public PC findById(Long id) {
        return pc;
      }
    };
  }
}
