package com.lazydev.pc.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class PCClientRequestServiceTest {

  @Test
  void executeCommandFallsBackToProvisionedMachinePortAndRemembersIt() {
    PC pc = new PC(1L, "Windows Server 2025", "192.168.0.114", "AA:BB:CC:DD:EE:FF",
        "Windows", true, null, false, new PCGroup());
    pc.setClientPort(9876);

    ProvisioningJobSshUpdateInfo provisioning = new ProvisioningJobSshUpdateInfo(
        302L,
        "192.168.0.114",
        22,
        ProvisioningTargetOs.WINDOWS,
        ProvisioningJobStatus.SUCCEEDED,
        "Windows Server 2025",
        12345,
        "remote-administration",
        "C:\\ProgramData\\ClientMachine\\ClientMachine.exe",
        "C:\\ProgramData\\remote-administration\\conf.json",
        false,
        7L);

    AtomicReference<Integer> rememberedPort = new AtomicReference<>();
    PCClientRequestService service = new PCClientRequestService(
        new RestTemplateBuilder(),
        stubProvisioningJobRepository(List.of(provisioning), Collections.emptyList()),
        new PCService(null, null, null, null, null, null, null, null) {
          @Override
          public void updateClientPort(Long pcId, Integer clientPort) {
            rememberedPort.set(clientPort);
          }
        }) {
          @Override
          protected RestTemplate createRestTemplate() {
            return new RestTemplate() {
              @Override
              public <T> T getForObject(URI url, Class<T> responseType) {
                if (url.toString().contains(":9876/")) {
                  throw new ResourceAccessException("Connection refused");
                }
                assertThat(url.toString()).contains(":12345/command?cmd=");
                return responseType.cast("{\"result\":\"ok\"}");
              }
            };
          }
        };

    String response = service.executeCommand(pc, "update", null);

    assertThat(response).isEqualTo("{\"result\":\"ok\"}");
    assertThat(pc.getClientPort()).isEqualTo(12345);
    assertThat(rememberedPort.get()).isEqualTo(12345);
  }

  private ProvisioningJobRepository stubProvisioningJobRepository(
      List<ProvisioningJobSshUpdateInfo> byTargetHost,
      List<ProvisioningJobSshUpdateInfo> byPcName) {
    return (ProvisioningJobRepository) Proxy.newProxyInstance(
        ProvisioningJobRepository.class.getClassLoader(),
        new Class<?>[]{ProvisioningJobRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            if ("toString".equals(method.getName())) {
              return "StubProvisioningJobRepository";
            }
            if ("hashCode".equals(method.getName())) {
              return System.identityHashCode(proxy);
            }
            if ("equals".equals(method.getName())) {
              return proxy == args[0];
            }
          }
          return switch (method.getName()) {
            case "findSshUpdateInfoByTargetHostOrderByCreatedAtDesc" -> byTargetHost;
            case "findSshUpdateInfoByPcNameIgnoreCaseOrderByCreatedAtDesc" -> byPcName;
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });
  }
}
