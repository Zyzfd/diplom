package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class CalculateLinux implements OS {
  private String name = "Calculate";
  private String poweroffCommand = "poweroff";
  private String rebootCommand = "reboot";
  private String updateCommand = "cl-update -y";
  private String getApplicationsCommand = "equery list '*' -F '$category/$name $fullversion' | "
      + "awk 'BEGIN{print \"[\"} " + "{printf \"%s{\\\"name\\\":\\\"%s\\\","
      + "\\\"version\\\":\\\"%s\\\","
      + "\\\"installSource\\\":\\\"equery\\\"}\","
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
