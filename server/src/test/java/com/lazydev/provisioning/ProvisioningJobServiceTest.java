package com.lazydev.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.service.ProvisioningJobService;
import org.junit.jupiter.api.Test;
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
}
