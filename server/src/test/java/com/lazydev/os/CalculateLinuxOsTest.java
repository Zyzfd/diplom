package com.lazydev.os;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.os.classes.CalculateLinux;
import org.junit.jupiter.api.Test;

class CalculateLinuxOsTest {

  @Test
  void updateCommandUsesPython3ForCalculateWrapperAndKeepsOffFlag() {
    CalculateLinux calculateLinux = new CalculateLinux();

    String command = calculateLinux.updateCommand();

    assertThat(command)
        .contains("command -v python3")
        .contains("python3 -c \"import calculate.core.core_main\"")
        .contains("python3 /usr/bin/cl-update -o OFF -y")
        .contains("cl-update -o OFF -y");
  }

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
        .contains("import importlib.util, os, sys, portage")
        .contains("getattr(portage, \"__path__\", [])")
        .contains("find_spec(\"portage\")")
        .contains("emerge_main([\"--verbose\",\"--noreplace\",\"x11-misc/x11vnc\"])")
        .contains("import _emerge.main; rc=_emerge.main.emerge_main")
        .contains("sys.path.insert(0, portage_root); import _emerge.main; rc=_emerge.main.emerge_main")
        .contains("mod=runpy.run_path(emerge_main); rc=mod[\"emerge_main\"]")
        .contains("returned success but binary is still unavailable")
        .contains("--- $py direct _emerge.main.emerge_main() failed ---")
        .contains("--- $py path-adjusted _emerge.main.emerge_main() failed ---")
        .contains("find /usr/lib /usr/lib64 /usr/local/lib /usr/local/lib64 /usr/libexec -path '*/_emerge/main.py'")
        .contains("--- $py filesystem _emerge/main.py emerge_main() failed ---")
        .contains("--- Calculate install log ---")
        .contains("Installed package dirs:")
        .contains("Binary search after install:")
        .contains("x11-misc/x11vnc")
        .contains("install x11vnc manually")
        .contains("/etc/remote-administration/x11vnc-launcher.sh")
        .contains("/proc/[0-9]*/environ")
        .contains(".Xauthority")
        .contains("-auth \"$xauthority\"")
        .contains("-noshm")
        .contains("sleep 5")
        .contains("/etc/systemd/system/x11vnc.service")
        .contains("/etc/init.d/x11vnc")
        .contains("ExecStart=/etc/remote-administration/x11vnc-launcher.sh")
        .contains("command=\"/etc/remote-administration/x11vnc-launcher.sh\"")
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
        .contains("import importlib.util, os, sys, portage")
        .contains("getattr(portage, \"__path__\", [])")
        .contains("find_spec(\"portage\")")
        .contains("emerge_main([\"--verbose\",\"--noreplace\",\"sys-apps/ethtool\"])")
        .contains("import _emerge.main; rc=_emerge.main.emerge_main")
        .contains("sys.path.insert(0, portage_root); import _emerge.main; rc=_emerge.main.emerge_main")
        .contains("mod=runpy.run_path(emerge_main); rc=mod[\"emerge_main\"]")
        .contains("returned success but binary is still unavailable")
        .contains("--- $py direct _emerge.main.emerge_main() failed ---")
        .contains("--- $py path-adjusted _emerge.main.emerge_main() failed ---")
        .contains("find /usr/lib /usr/lib64 /usr/local/lib /usr/local/lib64 /usr/libexec -path '*/_emerge/main.py'")
        .contains("--- $py filesystem _emerge/main.py emerge_main() failed ---")
        .contains("Installed package dirs:")
        .contains("Binary search after install:")
        .contains("sys-apps/ethtool")
        .contains("install ethtool manually")
        .contains("/etc/systemd/system/wol-setup.service")
        .contains("/etc/init.d/wol-setup")
        .contains("rc-update add net-online default")
        .contains("rc-service wol-setup");
  }
}
