package com.lazydev.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.provisioning.model.ProvisioningJob;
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
    assertThat(command).contains("rc-update add \"remote-administration\" default");
    assertThat(command).contains("rc-service \"remote-administration\" start");
    assertThat(command).contains("/etc/init.d/remote-administration");
    assertThat(openRcScript).contains("#!/sbin/openrc-run");
    assertThat(openRcScript).contains("command=\"/opt/clientmachine/clientmachine\"");
    assertThat(openRcScript).contains("pidfile=\"/run/remote-administration.pid\"");
  }
}
