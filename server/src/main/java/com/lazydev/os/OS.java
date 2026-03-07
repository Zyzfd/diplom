package com.lazydev.os;

public interface OS {
  public String name();

  public String poweroffCommand();

  public String rebootCommand();

  public String updateCommand();

  public String getApplicationsCommand();
}
