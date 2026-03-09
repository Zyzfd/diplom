package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCClientUpdateStatusDto;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.service.ClientUpdateService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.service.ProvisioningJobService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;

class ClientUpdateServiceTest {

  @Test
  void getStatusDetectsAvailableUpdate() {
    PC pc = pc(1L, "Arch Linux", "1.0.0", "192.168.0.10");
    PCService pcService = stubPcService(pc);
    ProvisioningJobService provisioningJobService = stubProvisioningJobService(
        ProvisioningTargetOs.LINUX,
        "1.1.0",
        "https://example.invalid/clientmachine-linux");
    ClientUpdateService service = new ClientUpdateService(
        pcService, provisioningJobService, new RestTemplateBuilder());

    PCClientUpdateStatusDto status = service.getStatus(1L);

    assertThat(status.getUpdateAvailable()).isTrue();
    assertThat(status.getCurrentVersion()).isEqualTo("1.0.0");
    assertThat(status.getLatestVersion()).isEqualTo("1.1.0");
  }

  @Test
  void triggerUpdateSkipsRemoteCallWhenAlreadyUpToDate() {
    PC pc = pc(2L, "Windows Server", "1.1.0", "192.168.0.20");
    PCService pcService = stubPcService(pc);
    ProvisioningJobService provisioningJobService = stubProvisioningJobService(
        ProvisioningTargetOs.WINDOWS,
        "1.1.0",
        "https://example.invalid/clientmachine.exe");
    ClientUpdateService service = new ClientUpdateService(
        pcService, provisioningJobService, new RestTemplateBuilder());

    PCClientUpdateStatusDto status = service.triggerUpdate(2L);

    assertThat(status.getUpdateAvailable()).isFalse();
    assertThat(status.getMessage()).isEqualTo("ClientMachine is already up to date");
  }

  private PCService stubPcService(PC pc) {
    return new PCService(null, null, null, null, null, null, null) {
      @Override
      public PC findById(Long id) {
        return pc;
      }
    };
  }

  private ProvisioningJobService stubProvisioningJobService(
      ProvisioningTargetOs expectedOs,
      String latestVersion,
      String downloadUrl) {
    return new ProvisioningJobService(null, null, null, null, null, null, null, null) {
      @Override
      public LatestClientRelease resolveLatestClientRelease(ProvisioningTargetOs targetOs) {
        assertThat(targetOs).isEqualTo(expectedOs);
        return new LatestClientRelease(latestVersion, downloadUrl);
      }

      @Override
      public String normalizeClientVersion(String version) {
        return version;
      }
    };
  }

  private PC pc(Long id, String os, String version, String ip) {
    PC pc = new PC(id, "MainPc", ip, "AA:BB:CC:DD:EE:FF", os, true, null, false, new PCGroup());
    pc.setClientVersion(version);
    return pc;
  }
}
