package com.lazydev.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningJobPageDto;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.provisioning.service.ProvisioningJobService;
import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

class ProvisioningJobServiceTest {

  @Test
  void linuxServiceInstallCommandSupportsSystemdAndOpenRc() {
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, new ObjectMapper(), null);
    ProvisioningJob job = new ProvisioningJob();
    job.setServiceName("remote-administration");
    job.setClientInstallPath("/opt/clientmachine/clientmachine");
    job.setConfigPath("/etc/remote-administration/conf.json");

    String command = ReflectionTestUtils.invokeMethod(service,
        "buildLinuxServiceInstallCommand", job);
    String openRcScript = ReflectionTestUtils.invokeMethod(service,
        "buildOpenRcServiceScript", job);

    assertThat(command).contains("systemctl daemon-reload");
    assertThat(command).contains("/etc/systemd/system/remote-administration.service");
    assertThat(command).contains("rc-update add net-online default");
    assertThat(command).contains("rc-update add \"remote-administration\" default");
    assertThat(command).contains("rc-service \"remote-administration\" start");
    assertThat(command).contains("/etc/init.d/remote-administration");
    assertThat(openRcScript).contains("#!/sbin/openrc-run");
    assertThat(openRcScript).contains("command=\"/opt/clientmachine/clientmachine\"");
    assertThat(openRcScript).contains("pidfile=\"/run/remote-administration.pid\"");
    assertThat(openRcScript).contains("need net");
    assertThat(openRcScript).contains("use net-online");
    assertThat(openRcScript).contains("after net-online");
  }

  @Test
  void linuxDownloadCommandValidatesElfHeader() {
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, new ObjectMapper(), null);
    ProvisioningJob job = new ProvisioningJob();
    job.setClientDownloadUrl("https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux");
    job.setClientInstallPath("/opt/remote-administration/remote-administration");

    String command = ReflectionTestUtils.invokeMethod(service,
        "buildLinuxClientDownloadCommand", job);

    assertThat(command).contains("curl -fsSL");
    assertThat(command).contains("header=$(od -An -tx1 -N4");
    assertThat(command).contains("Downloaded file is not a Linux ELF binary");
    assertThat(command).contains("chmod +x");
  }

  @Test
  void windowsProvisioningInstallsWindowsService() {
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, new ObjectMapper(), null);
    ProvisioningJob job = new ProvisioningJob();
    job.setServiceName("ClientMachine");
    job.setClientInstallPath("C:\\ProgramData\\ClientMachine\\ClientMachine.exe");
    job.setConfigPath("C:\\ProgramData\\remote-administration\\conf.json");
    job.setClientDownloadUrl("https://downloads.example/clientmachine.exe");

    String script = ReflectionTestUtils.invokeMethod(service,
        "buildWindowsScript", job, "{\n  \"group\": \"mainpc\"\n}");

    assertThat(script).contains("New-Service -Name $serviceName");
    assertThat(script).contains("--service --service-name");
    assertThat(script).contains("Start-Service -Name $serviceName");
    assertThat(script).contains("sc.exe delete $serviceName");
    assertThat(script).contains("sc.exe config $serviceName start= delayed-auto");
    assertThat(script).contains("sc.exe config $serviceName depend= Tcpip/NlaSvc");
    assertThat(script).doesNotContain("Register-ScheduledTask");
    assertThat(script).doesNotContain("Start-ScheduledTask");
  }

  @Test
  void releaseAssetResolutionPrefersExplicitPackageUrlOverDirectAssetUrl() throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, objectMapper, null);
    ReflectionTestUtils.setField(service, "latestReleaseLinuxAssetName", "Machine client Binary");
    ReflectionTestUtils.setField(service, "latestReleaseLinuxFileName", "clientmachine-linux");
    ReflectionTestUtils.setField(service, "latestReleaseApiUrl",
        "https://gitlab.example/api/v4/projects/94/releases/permalink/latest");

    JsonNode releaseJson = objectMapper.readTree("""
        {
          "assets": {
            "links": [
              {
                "name": "Machine client Binary",
                "url": "https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux",
                "direct_asset_url": "/main/diplom/-/releases/abc/downloads/clientmachine-linux"
              }
            ]
          }
        }
        """);

    String resolved = ReflectionTestUtils.invokeMethod(service,
        "findClientAssetUrl", releaseJson, ProvisioningTargetOs.LINUX);

    assertThat(resolved).isEqualTo(
        "https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux");
  }

  @Test
  void findJobsPageReturnsRequestedPage() {
    ProvisioningJob firstJob = new ProvisioningJob();
    ReflectionTestUtils.setField(firstJob, "id", 101L);
    firstJob.setStatus(ProvisioningJobStatus.RUNNING);
    firstJob.setStatusMessage("Running");
    firstJob.setExecutionLog("step 1");
    firstJob.setTargetHost("192.168.0.10");
    firstJob.setTargetPort(22);
    firstJob.setTargetOs(ProvisioningTargetOs.LINUX);
    firstJob.setServerUrl("https://server.example");
    firstJob.setPcGroup("class1");
    firstJob.setAdapter("auto");
    firstJob.setMachinePort(9876);
    firstJob.setServiceName("ClientMachine");
    firstJob.setClientInstallPath("/opt/clientmachine/clientmachine");
    firstJob.setConfigPath("/etc/remote-administration/conf.json");
    firstJob.setUseSudo(true);
    firstJob.setCreatedAt(new Date());
    firstJob.setCredential(stubCredential(10L));

    ProvisioningJob secondJob = new ProvisioningJob();
    ReflectionTestUtils.setField(secondJob, "id", 102L);
    secondJob.setStatus(ProvisioningJobStatus.SUCCEEDED);
    secondJob.setStatusMessage("Done");
    secondJob.setExecutionLog("step 2");
    secondJob.setTargetHost("192.168.0.11");
    secondJob.setTargetPort(22);
    secondJob.setTargetOs(ProvisioningTargetOs.LINUX);
    secondJob.setServerUrl("https://server.example");
    secondJob.setPcGroup("class2");
    secondJob.setAdapter("auto");
    secondJob.setMachinePort(9876);
    secondJob.setServiceName("ClientMachine");
    secondJob.setClientInstallPath("/opt/clientmachine/clientmachine");
    secondJob.setConfigPath("/etc/remote-administration/conf.json");
    secondJob.setUseSudo(false);
    secondJob.setCreatedAt(new Date());
    secondJob.setCredential(stubCredential(11L));

    AtomicReference<Pageable> requestedPageable = new AtomicReference<>();
    ProvisioningJobRepository repository = stubPagedJobRepository(
        List.of(firstJob, secondJob), requestedPageable);
    ProvisioningJobService service = new ProvisioningJobService(
        repository, null, null, null, null, null, new ObjectMapper(), null);

    ProvisioningJobPageDto result = service.findJobsPage(2, 15);

    assertThat(requestedPageable.get()).isNotNull();
    assertThat(requestedPageable.get().getPageNumber()).isEqualTo(2);
    assertThat(requestedPageable.get().getPageSize()).isEqualTo(15);
    assertThat(result.getPage()).isEqualTo(2);
    assertThat(result.getSize()).isEqualTo(15);
    assertThat(result.getTotalElements()).isEqualTo(32);
    assertThat(result.getTotalPages()).isEqualTo(3);
    assertThat(result.getContent()).hasSize(2);
    assertThat(result.getContent().getFirst().getCredentialId()).isEqualTo(10L);
    assertThat(result.getContent().get(1).getCredentialId()).isEqualTo(11L);
  }

  private ProvisioningJobRepository stubPagedJobRepository(List<ProvisioningJob> jobs,
      AtomicReference<Pageable> requestedPageable) {
    return (ProvisioningJobRepository) Proxy.newProxyInstance(
        ProvisioningJobRepository.class.getClassLoader(),
        new Class[] {ProvisioningJobRepository.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "findAll" -> {
            Pageable pageable = (Pageable) args[0];
            requestedPageable.set(pageable);
            yield new PageImpl<>(jobs, pageable, 42);
          }
          case "findById" -> Optional.empty();
          case "toString" -> "ProvisioningJobRepositoryStub";
          case "hashCode" -> System.identityHashCode(proxy);
          case "equals" -> proxy == args[0];
          default -> throw new UnsupportedOperationException(
              "Unexpected repository method: " + method.getName());
        });
  }

  private com.lazydev.provisioning.model.ProvisioningCredential stubCredential(Long id) {
    com.lazydev.provisioning.model.ProvisioningCredential credential =
        new com.lazydev.provisioning.model.ProvisioningCredential();
    ReflectionTestUtils.setField(credential, "id", id);
    return credential;
  }

  @Test
  void linuxDownloadCommandValidatesElfHeader() {
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, new ObjectMapper(), null);
    ProvisioningJob job = new ProvisioningJob();
    job.setClientDownloadUrl("https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux");
    job.setClientInstallPath("/opt/remote-administration/remote-administration");

    String command = ReflectionTestUtils.invokeMethod(service,
        "buildLinuxClientDownloadCommand", job);

    assertThat(command).contains("curl -fsSL");
    assertThat(command).contains("header=$(od -An -tx1 -N4");
    assertThat(command).contains("Downloaded file is not a Linux ELF binary");
    assertThat(command).contains("chmod +x");
  }

  @Test
  void windowsProvisioningInstallsWindowsService() {
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, new ObjectMapper(), null);
    ProvisioningJob job = new ProvisioningJob();
    job.setServiceName("ClientMachine");
    job.setClientInstallPath("C:\\ProgramData\\ClientMachine\\ClientMachine.exe");
    job.setConfigPath("C:\\ProgramData\\remote-administration\\conf.json");
    job.setClientDownloadUrl("https://downloads.example/clientmachine.exe");

    String script = ReflectionTestUtils.invokeMethod(service,
        "buildWindowsScript", job, "{\n  \"group\": \"mainpc\"\n}");

    assertThat(script).contains("New-Service -Name $serviceName");
    assertThat(script).contains("--service --service-name");
    assertThat(script).contains("Start-Service -Name $serviceName");
    assertThat(script).contains("sc.exe delete $serviceName");
    assertThat(script).contains("sc.exe config $serviceName start= delayed-auto");
    assertThat(script).contains("sc.exe config $serviceName depend= Tcpip/NlaSvc");
    assertThat(script).doesNotContain("Register-ScheduledTask");
    assertThat(script).doesNotContain("Start-ScheduledTask");
  }

  @Test
  void releaseAssetResolutionPrefersExplicitPackageUrlOverDirectAssetUrl() throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    ProvisioningJobService service = new ProvisioningJobService(
        null, null, null, null, null, null, objectMapper, null);
    ReflectionTestUtils.setField(service, "latestReleaseLinuxAssetName", "Machine client Binary");
    ReflectionTestUtils.setField(service, "latestReleaseLinuxFileName", "clientmachine-linux");
    ReflectionTestUtils.setField(service, "latestReleaseApiUrl",
        "https://gitlab.example/api/v4/projects/94/releases/permalink/latest");

    JsonNode releaseJson = objectMapper.readTree("""
        {
          "assets": {
            "links": [
              {
                "name": "Machine client Binary",
                "url": "https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux",
                "direct_asset_url": "/main/diplom/-/releases/abc/downloads/clientmachine-linux"
              }
            ]
          }
        }
        """);

    String resolved = ReflectionTestUtils.invokeMethod(service,
        "findClientAssetUrl", releaseJson, ProvisioningTargetOs.LINUX);

    assertThat(resolved).isEqualTo(
        "https://gitlab.example/api/v4/projects/94/packages/generic/diplom-binaries/abc/clientmachine-linux");
  }
}
