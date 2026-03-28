package com.lazydev.remotedesktop.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RemoteDesktopProtocolSettingsDto {
  private Boolean enabled;
  private String host;
  private String resolvedHost;
  private Integer port;
  private String username;
  private String domain;
  private Boolean readOnly;
  private Boolean hasPassword;
  private Long credentialId;
  private String credentialName;
}
