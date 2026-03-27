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
        .contains("pf=\"$(basename \"$pkg_dir\")\"")
        .contains("parsed_name")
        .contains("parsed_version")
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
        .contains("REMOTE_ADMIN_LAST_INSTALLED_BIN")
        .contains("X11VNC_BIN")
        .contains("import portage")
        .contains("import importlib.util, os, runpy, sys, portage")
        .contains("getattr(portage, \"__path__\", [])")
        .contains("find_spec(\"portage\")")
        .contains("sys.argv=[\"emerge\",\"--verbose\",\"--noreplace\",\"net-misc/x11vnc\"]")
        .contains("runpy.run_path(spec.origin, run_name=\"__main__\")")
        .contains("runpy.run_module(\"_emerge.main\", run_name=\"__main__\", alter_sys=True)")
        .contains("returned success but binary is still unavailable")
        .contains("--- $py run_path(_emerge.main spec) failed ---")
        .contains("--- $py run_module(_emerge.main) failed ---")
        .contains("find /usr/lib /usr/lib64 /usr/local/lib /usr/local/lib64 /usr/libexec -path '*/_emerge/main.py'")
        .contains("runpy.run_path(emerge_main, run_name=\"__main__\")")
        .contains("--- $py filesystem _emerge/main.py search failed ---")
        .contains("--- Calculate install log ---")
        .contains("net-misc/x11vnc")
        .contains("install x11vnc manually")
        .contains("/etc/systemd/system/x11vnc.service")
        .contains("/etc/init.d/x11vnc")
        .contains("rc-update add net-online default")
        .contains("rc-service x11vnc")
        .doesNotContain("equery");
  }

  @Test
  void autoConfigureWakeOnLanCommandUsesPortageAwareInstallFallback() {
    CalculateLinux calculateLinux = new CalculateLinux();

    String command = calculateLinux.autoConfigureWakeOnLanCommand();

    assertThat(command)
        .contains("command -v ethtool")
        .contains("REMOTE_ADMIN_LAST_INSTALLED_BIN")
        .contains("ETHTOOL_BIN")
        .contains("import portage")
        .contains("import importlib.util, os, runpy, sys, portage")
        .contains("getattr(portage, \"__path__\", [])")
        .contains("find_spec(\"portage\")")
        .contains("sys.argv=[\"emerge\",\"--verbose\",\"--noreplace\",\"sys-apps/ethtool\"]")
        .contains("runpy.run_path(spec.origin, run_name=\"__main__\")")
        .contains("runpy.run_module(\"_emerge.main\", run_name=\"__main__\", alter_sys=True)")
        .contains("returned success but binary is still unavailable")
        .contains("--- $py run_path(_emerge.main spec) failed ---")
        .contains("--- $py run_module(_emerge.main) failed ---")
        .contains("find /usr/lib /usr/lib64 /usr/local/lib /usr/local/lib64 /usr/libexec -path '*/_emerge/main.py'")
        .contains("runpy.run_path(emerge_main, run_name=\"__main__\")")
        .contains("--- $py filesystem _emerge/main.py search failed ---")
        .contains("sys-apps/ethtool")
        .contains("install ethtool manually")
        .contains("/etc/systemd/system/wol-setup.service")
        .contains("/etc/init.d/wol-setup")
        .contains("rc-update add net-online default")
        .contains("rc-service wol-setup");
  }
}
