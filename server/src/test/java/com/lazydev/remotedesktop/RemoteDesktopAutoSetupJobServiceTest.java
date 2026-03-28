package com.lazydev.remotedesktop;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupJobStatus;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.service.RemoteDesktopAutoSetupJobService;
import com.lazydev.remotedesktop.service.RemoteDesktopService;
import com.lazydev.util.validation.ValidatorUtil;
import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RemoteDesktopAutoSetupJobServiceTest {
  @Test
  void startJobCompletesWithSucceededStatus() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = pc(21L, "Arch Linux");
    AtomicReference<String> commandRef = new AtomicReference<>();
    RemoteDesktopService remoteDesktopService = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Starting x11vnc setup\\nAutomatic x11vnc setup finished on port 5900\"}",
            commandRef));

    Executor inlineExecutor = Runnable::run;
    RemoteDesktopAutoSetupJobService jobService = new RemoteDesktopAutoSetupJobService(
        remoteDesktopService,
        pcServiceReturning(pc),
        inlineExecutor);

    RemoteDesktopAutoSetupRequestDto request = new RemoteDesktopAutoSetupRequestDto();
    request.setReadOnly(true);

    var job = jobService.start(21L, request);

    assertThat(job.status()).isEqualTo(RemoteDesktopAutoSetupJobStatus.SUCCEEDED);
    assertThat(job.protocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(job.message()).contains("VNC");
    assertThat(job.settings()).isNotNull();
    assertThat(job.settings().getProtocol()).isEqualTo(RemoteDesktopProtocol.VNC);
    assertThat(job.settings().getPort()).isEqualTo(5900);
    assertThat(job.commandResult()).contains("Automatic x11vnc setup finished");
    assertThat(job.startedAt()).isNotNull();
    assertThat(job.finishedAt()).isNotNull();
    assertThat(commandRef.get()).contains("x11vnc");

    var fetchedJob = jobService.get(21L, job.jobId());
    assertThat(fetchedJob.status()).isEqualTo(RemoteDesktopAutoSetupJobStatus.SUCCEEDED);
  }

  @Test
  void startJobCapturesFailureStatusAndMessage() {
    SecretCryptoService cryptoService = new SecretCryptoService("test-crypto-secret");
    cryptoService.init();

    PC pc = pc(22L, "Calculate Linux");
    RemoteDesktopService remoteDesktopService = new RemoteDesktopService(
        pcServiceReturning(pc),
        savingPcRepository(),
        new ValidatorUtil(),
        cryptoService,
        new ObjectMapper(),
        clientRequestServiceReturning(
            "{\"result\":\"Failed to install x11-misc/x11vnc on Calculate Linux\"}",
            new AtomicReference<>()));

    RemoteDesktopAutoSetupJobService jobService = new RemoteDesktopAutoSetupJobService(
        remoteDesktopService,
        pcServiceReturning(pc),
        Runnable::run);

    var job = jobService.start(22L, new RemoteDesktopAutoSetupRequestDto());

    assertThat(job.status()).isEqualTo(RemoteDesktopAutoSetupJobStatus.FAILED);
    assertThat(job.message()).contains("Failed to install x11-misc/x11vnc");
    assertThat(job.finishedAt()).isNotNull();
    assertThat(job.settings()).isNull();
  }

  private PC pc(Long id, String os) {
    PC pc = new PC();
    ReflectionTestUtils.setField(pc, "id", id);
    pc.setName("Test PC");
    pc.setIp("10.0.0.50");
    pc.setMac("AA:BB:CC:DD:EE:50");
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

  private PCClientRequestService clientRequestServiceReturning(
      String response,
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
