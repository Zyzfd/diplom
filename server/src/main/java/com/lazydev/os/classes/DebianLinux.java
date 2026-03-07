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
}
