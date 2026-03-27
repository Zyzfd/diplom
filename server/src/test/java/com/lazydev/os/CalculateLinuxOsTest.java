package com.lazydev.os;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.os.classes.CalculateLinux;
import org.junit.jupiter.api.Test;

class CalculateLinuxOsTest {

  @Test
  void getApplicationsCommandReadsPortageDatabaseDirectly() {
    CalculateLinux calculateLinux = new CalculateLinux();

    String command = calculateLinux.getApplicationsCommand();

    assertThat(command)
        .contains("/var/db/pkg")
        .contains("\"installSource\":\"portage\"")
        .doesNotContain("equery list")
        .doesNotContain("gentoolkit");
  }

  @Test
  void autoConfigureVncCommandPrefersExistingBinaryAndUsesPortageAwareInstallFallback() {
    CalculateLinux calculateLinux = new CalculateLinux();

    String command = calculateLinux.autoConfigureVncCommand("secret");

    assertThat(command)
        .contains("command -v x11vnc")
        .contains("import portage")
        .contains("/usr/lib/python-exec/python${py_minor}/emerge")
        .contains("net-misc/x11vnc")
        .contains("install net-misc/x11vnc manually")
        .doesNotContain("equery");
  }

  @Test
  void autoConfigureWakeOnLanCommandUsesPortageAwareInstallFallback() {
    CalculateLinux calculateLinux = new CalculateLinux();

    String command = calculateLinux.autoConfigureWakeOnLanCommand();

    assertThat(command)
        .contains("command -v ethtool")
        .contains("import portage")
        .contains("/usr/lib/python-exec/python${py_minor}/emerge")
        .contains("sys-apps/ethtool")
        .contains("install sys-apps/ethtool manually");
  }
}
