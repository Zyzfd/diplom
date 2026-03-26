package com.lazydev.pc.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WakeOnLanAutoSetupServiceTest {

  @Test
  void autoConfigureWindowsWolExecutesPowershellAndPersistsDefaults() {
    PC pc = buildPc(31L, "Windows Server 2025");

    AtomicReference<String> commandRef = new AtomicReference<>();
    WakeOnLanAutoSetupService service = new WakeOnLanAutoSetupService(
        pcServiceReturning(pc),
        clientRequestServiceReturning("{\"result\":\"WOL configured\"}", commandRef),
        new ObjectMapper());

    PCWolAutoSetupResultDto result = service.autoConfigure(31L, new PCWolDto());

    assertThat(result.getBroadcastIp()).isEqualTo("255.255.255.255");
    assertThat(result.getWolPort()).isEqualTo(9);
    assertThat(result.getCommandResult()).isEqualTo("WOL configured");
    assertThat(commandRef.get()).startsWith("powershell.exe ");
  }

  @Test
  void autoConfigureLinuxWolKeepsExistingBroadcastAndPort() {
    PC pc = buildPc(32L, "Debian Linux");
    pc.setBroadcastIp("192.168.0.255");
    pc.setWolPort(7);

    AtomicReference<String> commandRef = new AtomicReference<>();
    WakeOnLanAutoSetupService service = new WakeOnLanAutoSetupService(
        pcServiceReturning(pc),
        clientRequestServiceReturning("{\"result\":\"wake-on-lan ready\"}", commandRef),
        new ObjectMapper());

    PCWolAutoSetupResultDto result = service.autoConfigure(32L, new PCWolDto());

    assertThat(result.getBroadcastIp()).isEqualTo("192.168.0.255");
    assertThat(result.getWolPort()).isEqualTo(7);
    assertThat(commandRef.get()).contains("ethtool").contains("wol-setup.service");
  }

  private PC buildPc(Long id, String os) {
    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", id);
    pc.setName("Host-" + id);
    pc.setIp("192.168.0.10");
    pc.setMac("AA:BB:CC:DD:EE:FF");
    pc.setOs(os);
    pc.setAlive(true);
    pc.setRegistrationDate(new Date());
    pc.setIsUpdate(false);
    pc.setPcGroup(new PCGroup("lab"));
    return pc;
  }

  private PCService pcServiceReturning(PC pc) {
    return new PCService(null, null, null, null, null, null, null, null) {
      @Override
      public PC findById(Long id) {
        return pc;
      }

      @Override
      public PC updateWolSettings(Long pcId, String broadcastIp, Integer wolPort) {
        if (broadcastIp != null && !broadcastIp.isBlank()) {
          pc.setBroadcastIp(broadcastIp);
        }
        if (wolPort != null) {
          pc.setWolPort(wolPort);
        }
        return pc;
      }
    };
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
