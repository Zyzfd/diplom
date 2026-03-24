package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class DebianLinux implements OS {
  private String name = "Debian";
  private String poweroffCommand = "systemctl poweroff";
  private String rebootCommand = "systemctl reboot";
  private String updateCommand = "apt-get update -y ; apt-get upgrade -y";
  private String getApplicationsCommand = "dpkg-query -W -f '${status} ${package} ${version}\\n' | "
      + "sed -n 's/^install ok installed //p' | " + "awk 'BEGIN{print \"[\"} "
      + "{printf \"%s{\\\"name\\\":\\\"%s\\\"," + "\\\"version\\\":\\\"%s\\\","
      + "\\\"installSource\\\":\\\"dpkg\\\"}\","
      + " (NR>1?\",\" : \"\"), $1, $2} " + "END{print \"]\"}'";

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
    return buildX11VncSetupCommand(
        "export DEBIAN_FRONTEND=noninteractive\napt-get update -y\napt-get install -y x11vnc",
        password);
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

  private String shellQuote(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }
}
