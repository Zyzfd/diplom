package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class ArchLinux implements OS {
  private String name = "Arch";
  private String poweroffCommand = "systemctl poweroff";
  private String rebootCommand = "systemctl reboot";
  private String updateCommand = "pacman -Syyu";
  private String getApplicationsCommand = "pacman -Q | awk 'BEGIN{print \"[\"} "
      + "{printf \"%s{\\\"name\\\":\\\"%s\\\"," + "\\\"version\\\":\\\"%s\\\","
      + "\\\"installSource\\\":\\\"pacman\\\"}\","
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
