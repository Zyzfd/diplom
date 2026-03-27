package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class CalculateLinux implements OS {
  private String name = "Calculate";
  private String poweroffCommand = "poweroff";
  private String rebootCommand = "reboot";
  private String updateCommand = "cl-update -y";
  private String getApplicationsCommand = buildGetApplicationsCommand();

  @Override
  public String name() {
    return name;
  }

  @Override
  public String poweroffCommand() {
    return poweroffCommand;
  }

  @Override
  public String rebootCommand() {
    return rebootCommand;
  }

  @Override
  public String updateCommand() {
    return updateCommand;
  }

  @Override
  public String getApplicationsCommand() {
    return getApplicationsCommand;
  }

  @Override
  public String autoConfigureVncCommand(String password) {
    return buildX11VncSetupCommand(buildEnsureBinaryInstalledCommand(
        "x11vnc",
        "net-misc/x11vnc",
        "x11vnc"), password);
  }

  @Override
  public String autoConfigureWakeOnLanCommand() {
    return buildWakeOnLanSetupCommand(buildEnsureBinaryInstalledCommand(
        "ethtool",
        "sys-apps/ethtool",
        "ethtool"));
  }

  private String buildGetApplicationsCommand() {
    return """
        set -eu
        first=1
        printf '['
        for pkg_dir in /var/db/pkg/*/*; do
          [ -d "$pkg_dir" ] || continue
          name=""
          version=""
          if [ -f "$pkg_dir/PN" ]; then
            name="$(tr -d '\\n' <"$pkg_dir/PN")"
          fi
          if [ -f "$pkg_dir/PVR" ]; then
            version="$(tr -d '\\n' <"$pkg_dir/PVR")"
          elif [ -f "$pkg_dir/PV" ]; then
            version="$(tr -d '\\n' <"$pkg_dir/PV")"
          fi
          if [ -z "$name" ]; then
            name="$(basename "$pkg_dir")"
          fi
          if [ "$first" -eq 0 ]; then
            printf ','
          fi
          first=0
          printf '{"name":"%s","version":"%s","installSource":"portage"}' "$name" "$version"
        done
        printf ']'
        """;
  }

  private String buildX11VncSetupCommand(String installCommand, String password) {
    return """
        set -eu
        %s
        install -d -m 700 /etc/remote-administration
        x11vnc -storepasswd %s /etc/remote-administration/x11vnc.pass >/dev/null
        chmod 600 /etc/remote-administration/x11vnc.pass
        cat >/etc/systemd/system/x11vnc.service <<'EOF'
        [Unit]
        Description=Auto-configured x11vnc server
        After=graphical.target display-manager.service network.target
        Wants=graphical.target

        [Service]
        Type=simple
        ExecStart=/usr/bin/x11vnc -display WAIT:0 -auth guess -forever -loop -noxdamage -repeat -shared -rfbauth /etc/remote-administration/x11vnc.pass -rfbport 5900
        Restart=always
        RestartSec=3

        [Install]
        WantedBy=graphical.target
        EOF
        systemctl daemon-reload
        systemctl enable --now x11vnc.service
        printf 'Automatic x11vnc setup finished on port 5900\\n'
        systemctl --no-pager --full status x11vnc.service || true
        """.formatted(installCommand, shellQuote(password));
  }

  private String buildWakeOnLanSetupCommand(String installCommand) {
    return """
        set -eu
        %s
        IFACE="$(ip route show default 2>/dev/null | awk '/default/ {print $5; exit}')"
        if [ -z "$IFACE" ]; then
          IFACE="$(ip -o link show | awk -F': ' '$2 != "lo" {print $2; exit}')"
        fi
        if [ -z "$IFACE" ]; then
          echo 'No suitable network interface found for Wake-on-LAN setup'
          exit 1
        fi
        ETHTOOL_BIN="$(command -v ethtool)"
        cat >/etc/systemd/system/wol-setup.service <<EOF
        [Unit]
        Description=Auto-configured Wake-on-LAN for $IFACE
        After=network-online.target
        Wants=network-online.target

        [Service]
        Type=oneshot
        ExecStart=$ETHTOOL_BIN -s $IFACE wol g
        RemainAfterExit=yes

        [Install]
        WantedBy=multi-user.target
        EOF
        "$ETHTOOL_BIN" -s "$IFACE" wol g
        systemctl daemon-reload
        systemctl enable --now wol-setup.service
        printf 'Automatic Wake-on-LAN setup finished on interface %%s\\n' "$IFACE"
        "$ETHTOOL_BIN" "$IFACE" | grep -i 'Wake-on' || true
        printf 'Wake from full power-off still depends on BIOS/UEFI and NIC support.\\n'
        """.formatted(installCommand);
  }

  private String buildEnsureBinaryInstalledCommand(
      String binaryName, String packageAtom, String displayName) {
    return """
        if ! command -v %s >/dev/null 2>&1; then
          install_package() {
            tmp_log="$(mktemp)"
            for py in python3 python3.13 python3.12 python3.11 python3.10; do
              if ! command -v "$py" >/dev/null 2>&1; then
                continue
              fi
              if ! "$py" -c 'import portage' >/dev/null 2>&1; then
                continue
              fi
              py_minor="$("$py" -c 'import sys; print(f"{sys.version_info.major}.{sys.version_info.minor}")')"
              candidate="/usr/lib/python-exec/python${py_minor}/emerge"
              if [ -x "$candidate" ]; then
                if "$py" "$candidate" --noreplace %s >"$tmp_log" 2>&1; then
                  rm -f "$tmp_log"
                  return 0
                fi
              fi
              if [ -f /usr/bin/emerge ]; then
                if "$py" /usr/bin/emerge --noreplace %s >"$tmp_log" 2>&1; then
                  rm -f "$tmp_log"
                  return 0
                fi
              fi
            done
            rm -f "$tmp_log"
            return 1
          }
          if ! install_package; then
            echo 'Failed to install %s on Calculate Linux. Fix the local portage/python setup or install %s manually.' >&2
            exit 1
          fi
        fi
        command -v %s >/dev/null 2>&1 || {
          echo '%s is not available after installation attempt' >&2
          exit 1
        }
        """.formatted(
        binaryName,
        packageAtom,
        packageAtom,
        displayName,
        packageAtom,
        binaryName,
        displayName);
  }

  private String shellQuote(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }
}
