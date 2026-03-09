package com.lazydev.remotedesktop.model;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RemoteDesktopLaunchDto {
  private String launchUrl;
  private String authData;
  private Date expiresAt;
  private RemoteDesktopProtocol protocol;
}
