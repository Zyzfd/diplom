package com.lazydev.remotedesktop.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RemoteDesktopSettingsDto {
  private Long pcId;
  private Boolean enabled;
  private RemoteDesktopProtocol protocol;
  private String host;
  private String resolvedHost;
  private Integer port;
  private String username;
  private String domain;
  private Boolean readOnly;
  private Boolean hasPassword;
  private RemoteDesktopProtocolSettingsDto vnc;
  private RemoteDesktopProtocolSettingsDto rdp;
  private RemoteDesktopProtocolSettingsDto ssh;
}
