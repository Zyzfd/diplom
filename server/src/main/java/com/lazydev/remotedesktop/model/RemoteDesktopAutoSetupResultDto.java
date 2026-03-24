package com.lazydev.remotedesktop.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RemoteDesktopAutoSetupResultDto {
  private RemoteDesktopProtocol protocol;
  private String message;
  private String commandResult;
  private RemoteDesktopSettingsDto settings;
}
