package com.lazydev.os;

public interface OS {
  public String name();

  public String poweroffCommand();

  public String rebootCommand();

  public String updateCommand();

  public String getApplicationsCommand();

  default String autoConfigureRdpCommand() {
    throw new UnsupportedOperationException("RDP auto setup is not supported for " + name());
  }

  default String autoConfigureVncCommand(String password) {
    throw new UnsupportedOperationException("VNC auto setup is not supported for " + name());
  }

  default String autoConfigureWakeOnLanCommand() {
    throw new UnsupportedOperationException("Wake-on-LAN auto setup is not supported for " + name());
  }
}
