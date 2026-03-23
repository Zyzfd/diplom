package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCClientUpdateStatusDto;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.service.ClientUpdateService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningCredentialAuthType;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import com.lazydev.provisioning.service.ProvisioningJobService;
import com.lazydev.provisioning.service.SshRemoteExecutor;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ClientUpdateServiceTest {

  @Test
  void getStatusDetectsAvailableUpdate() {
    PC pc = pc(1L, "Arch Linux", "1.0.0", "192.168.0.10");
    ClientUpdateService service = new ClientUpdateService(
        stubPcService(pc),
        stubProvisioningJobService(
            ProvisioningTargetOs.LINUX,
            "1.1.0",
            "https://example.invalid/clientmachine-linux"),
        stubProvisioningJobRepository(Collections.emptyList(), Collections.emptyList()),
        stubCredentialService(null, null),
        new SshRemoteExecutor(1, 1));

    PCClientUpdateStatusDto status = service.getStatus(1L);

    assertThat(status.getUpdateAvailable()).isTrue();
    assertThat(status.getCurrentVersion()).isEqualTo("1.0.0");
    assertThat(status.getLatestVersion()).isEqualTo("1.1.0");
  }

  @Test
  void triggerUpdateSkipsSshWhenAlreadyUpToDate() {
    PC pc = pc(2L, "Windows Server", "1.1.0", "192.168.0.20");
    AtomicBoolean sshCalled = new AtomicBoolean(false);
    ClientUpdateService service = new ClientUpdateService(
        stubPcService(pc),
        stubProvisioningJobService(
            ProvisioningTargetOs.WINDOWS,
            "1.1.0",
            "https://example.invalid/clientmachine.exe"),
        stubProvisioningJobRepository(Collections.emptyList(), Collections.emptyList()),
        stubCredentialService(null, null),
        new SshRemoteExecutor(1, 1) {
          @Override
          public RemoteCommandResult execute(String host, Integer port, String username,
              ProvisioningCredentialAuthType authType, String secret, String command) {
            sshCalled.set(true);
            return new RemoteCommandResult(0, "unexpected");
          }
        });

    PCClientUpdateStatusDto status = service.triggerUpdate(2L);

    assertThat(status.getUpdateAvailable()).isFalse();
    assertThat(status.getMessage()).isEqualTo("ClientMachine is already up to date");
    assertThat(sshCalled.get()).isFalse();
  }

  @Test
  void triggerUpdateUsesSshProvisioningFlow() {
    PC pc = pc(3L, "Arch Linux", "1.0.0", "192.168.0.30");
    ProvisioningCredential credential = new ProvisioningCredential(
        9L,
        "linux-cred",
        "root",
        ProvisioningCredentialAuthType.SSH_PASSWORD,
        "encrypted",
        true,
        new Date(),
        new Date());
    ProvisioningJob job = new ProvisioningJob();
    job.setStatus(ProvisioningJobStatus.SUCCEEDED);
    job.setTargetHost("192.168.0.30");
    job.setTargetPort(22);
    job.setTargetOs(ProvisioningTargetOs.LINUX);
    job.setCredential(credential);
    job.setClientInstallPath("/opt/remote-administration/remote-administration");
    job.setConfigPath("/etc/remote-administration/conf.json");
    job.setServiceName("remote-administration");
    job.setUseSudo(true);

    AtomicReference<String> executedCommand = new AtomicReference<>();
    ClientUpdateService service = new ClientUpdateService(
        stubPcService(pc),
        stubProvisioningJobService(
            ProvisioningTargetOs.LINUX,
            "1.1.0",
            "https://example.invalid/clientmachine-linux"),
        stubProvisioningJobRepository(List.of(job), Collections.emptyList()),
        stubCredentialService(credential, "secret"),
        new SshRemoteExecutor(1, 1) {
          @Override
          public RemoteCommandResult execute(String host, Integer port, String username,
              ProvisioningCredentialAuthType authType, String secret, String command) {
            assertThat(host).isEqualTo("192.168.0.30");
            assertThat(port).isEqualTo(22);
            assertThat(username).isEqualTo("root");
            assertThat(authType).isEqualTo(ProvisioningCredentialAuthType.SSH_PASSWORD);
            assertThat(secret).isEqualTo("secret");
            executedCommand.set(command);
            return new RemoteCommandResult(0, "ClientMachine updated via SSH");
          }
        });

    PCClientUpdateStatusDto status = service.triggerUpdate(3L);

    assertThat(executedCommand.get()).contains("curl -fsSL");
    assertThat(executedCommand.get()).doesNotContain("__client_self_update__");
    assertThat(status.getMessage()).contains("ClientMachine updated via SSH");
  }

  @Test
  void windowsUpdateUsesMultipleShortPowerShellCommands() {
    ClientUpdateService service = new ClientUpdateService(
        stubPcService(pc(4L, "Windows Server", "1.0.0", "192.168.0.40")),
        stubProvisioningJobService(
            ProvisioningTargetOs.WINDOWS,
            "1.1.0",
            "https://example.invalid/clientmachine.exe"),
        stubProvisioningJobRepository(Collections.emptyList(), Collections.emptyList()),
        stubCredentialService(null, null),
        new SshRemoteExecutor(1, 1));
    ProvisioningJobSshUpdateInfo job = new ProvisioningJobSshUpdateInfo(
        11L,
        "192.168.0.40",
        22,
        ProvisioningTargetOs.WINDOWS,
        ProvisioningJobStatus.SUCCEEDED,
        "MainPc",
        9876,
        "ClientMachine",
        "C:\\ProgramData\\ClientMachine\\ClientMachine.exe",
        "C:\\ProgramData\\remote-administration\\conf.json",
        false,
        7L);

    @SuppressWarnings("unchecked")
    List<String> commands = ReflectionTestUtils.invokeMethod(service,
        "buildWindowsUpdateCommands",
        job,
        "https://example.invalid/clientmachine.exe",
        "C:\\ProgramData\\ClientMachine\\ClientMachine.exe");
    List<String> scripts = commands.stream()
        .map(this::decodePowershellScript)
        .toList();

    assertThat(commands).hasSize(5);
    assertThat(commands).allSatisfy(command -> assertThat(command.length()).isLessThan(8000));
    assertThat(scripts.get(0)).contains("Starting Windows client update");
    assertThat(scripts.get(0)).contains("Invoke-WebRequest -Uri $downloadUrl -OutFile $tempPath -UseBasicParsing");
    assertThat(scripts.get(1)).contains("Validated Windows executable");
    assertThat(scripts.get(2)).contains("Write-Step 'Stopping Windows service'");
    assertThat(scripts.get(3)).contains("$backupPath = $installPath + '.bak'");
    assertThat(scripts.get(3)).contains("Move-Item -Force -LiteralPath $installPath -Destination $backupPath");
    assertThat(scripts.get(3)).contains("Start-Sleep -Milliseconds 500");
    assertThat(scripts.get(4)).contains("Write-Step 'Starting Windows service'");
    assertThat(scripts.get(4)).contains("Write-Step 'Windows client update completed'");
    assertThat(scripts).allSatisfy(script -> {
      assertThat(script).doesNotContain("WaitForStatus");
      assertThat(script).doesNotContain("sc.exe config $serviceName depend= Tcpip/NlaSvc");
      assertThat(script).doesNotContain("New-Service -Name $serviceName");
    });
  }

  private PCService stubPcService(PC pc) {
    return new PCService(null, null, null, null, null, null, null, null) {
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

  private ProvisioningCredentialService stubCredentialService(
      ProvisioningCredential credential,
      String secret) {
    return new ProvisioningCredentialService(null, null, null, null, null) {
      @Override
      public ProvisioningCredential findEntityById(Long id) {
        return credential;
      }

      @Override
      public String decryptSecret(ProvisioningCredential value) {
        return secret;
      }
    };
  }

  private ProvisioningJobRepository stubProvisioningJobRepository(
      List<ProvisioningJob> byTargetHost,
      List<ProvisioningJob> byPcName) {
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
            case "findSshUpdateInfoByTargetHostOrderByCreatedAtDesc" ->
                byTargetHost.stream().map(job -> new com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo(
                    job.getId(),
                    job.getTargetHost(),
                    job.getTargetPort(),
                    job.getTargetOs(),
                    job.getStatus(),
                    job.getPcName(),
                    job.getMachinePort(),
                    job.getServiceName(),
                    job.getClientInstallPath(),
                    job.getConfigPath(),
                    job.getUseSudo(),
                    job.getCredential().getId())).toList();
            case "findSshUpdateInfoByPcNameIgnoreCaseOrderByCreatedAtDesc" ->
                byPcName.stream().map(job -> new com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo(
                    job.getId(),
                    job.getTargetHost(),
                    job.getTargetPort(),
                    job.getTargetOs(),
                    job.getStatus(),
                    job.getPcName(),
                    job.getMachinePort(),
                    job.getServiceName(),
                    job.getClientInstallPath(),
                    job.getConfigPath(),
                    job.getUseSudo(),
                    job.getCredential().getId())).toList();
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });
  }

  private PC pc(Long id, String os, String version, String ip) {
    PC pc = new PC(id, "MainPc", ip, "AA:BB:CC:DD:EE:FF", os, true, null, false, new PCGroup());
    pc.setClientVersion(version);
    return pc;
  }

  private String decodePowershellScript(String command) {
    String prefix = "-EncodedCommand ";
    int idx = command.indexOf(prefix);
    assertThat(idx).isGreaterThanOrEqualTo(0);
    String encoded = command.substring(idx + prefix.length()).trim();
    return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_16LE);
  }
}
