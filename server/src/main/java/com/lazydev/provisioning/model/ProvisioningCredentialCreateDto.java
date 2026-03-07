package com.lazydev.provisioning.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

public class ProvisioningCredentialCreateDto {
  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 64)
  private String name;

  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 128)
  private String username;

  @Getter
  @Setter
  @NotNull
  private ProvisioningCredentialAuthType authType;

  @Getter
  @Setter
  @NotBlank
  private String secret;

  @Getter
  @Setter
  private Boolean enabled = true;
}
