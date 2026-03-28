package com.lazydev.pc.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.model.PCWolAutoSetupJobDto;
import com.lazydev.pc.model.PCWolAutoSetupJobStatus;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
import java.util.Date;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WakeOnLanAutoSetupJobServiceTest {

  @Test
  void startRunsWakeOnLanSetupAsyncAndReturnsCompletedJob() {
    PC pc = buildPc(2202L);
    WakeOnLanAutoSetupService autoSetupService = new WakeOnLanAutoSetupService(
        pcServiceReturning(pc),
        new PCClientRequestService(null, null, null) {
          @Override
          public String executeCommand(PC target, String command, Long userId) {
            return "{\"result\":\"WOL ready\"}";
          }
        },
        new com.fasterxml.jackson.databind.ObjectMapper());

    Executor directExecutor = Runnable::run;
    WakeOnLanAutoSetupJobService service = new WakeOnLanAutoSetupJobService(
        autoSetupService,
        pcServiceReturning(pc),
        directExecutor);

    PCWolAutoSetupJobDto job = service.start(pc.getId(), new PCWolDto());

    assertThat(job.status()).isEqualTo(PCWolAutoSetupJobStatus.SUCCEEDED);
    assertThat(job.commandResult()).isEqualTo("WOL ready");
    assertThat(job.broadcastIp()).isEqualTo("255.255.255.255");
    assertThat(job.wolPort()).isEqualTo(9);
  }

  @Test
  void getFailsForUnknownJob() {
    PC pc = buildPc(2203L);
    WakeOnLanAutoSetupJobService service = new WakeOnLanAutoSetupJobService(
        new WakeOnLanAutoSetupService(
            pcServiceReturning(pc),
            new PCClientRequestService(null, null, null),
            new com.fasterxml.jackson.databind.ObjectMapper()),
        pcServiceReturning(pc),
        Runnable::run);

    assertThatThrownBy(() -> service.get(pc.getId(), "missing-job"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Не найдена задача автонастройки Wake-on-LAN");
  }

  private PC buildPc(Long id) {
    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", id);
    pc.setName("Host-" + id);
    pc.setIp("192.168.0.10");
    pc.setMac("AA:BB:CC:DD:EE:FF");
    pc.setOs("Calculate Linux");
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
}
