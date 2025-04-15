package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class ArchLinux implements OS {
  private String name = "Arch";
  private String poweroffCommand = "systemctl poweroff";
  private String updateCommand = "pacman -Syyu";
  private String getApplicationsCommand = "pacman -Q";

  @Override
  public String name() {
    return name;
  }

  @Override
  public String poweroffCommand() {
    return poweroffCommand;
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
