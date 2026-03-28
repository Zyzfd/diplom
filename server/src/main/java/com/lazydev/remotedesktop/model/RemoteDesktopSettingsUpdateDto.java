package com.lazydev.remotedesktop.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RemoteDesktopSettingsUpdateDto {
  @NotNull
  private Boolean enabled;

  private RemoteDesktopProtocol protocol;

  @Size(max = 255)
  private String host;

  @Min(1)
  @Max(65535)
  private Integer port;

  @Size(max = 128)
  private String username;

  @Size(max = 128)
  private String domain;

  @Size(max = 512)
  private String password;

  private Long credentialId;

  private Boolean readOnly;

  private Boolean clearPassword;
}
