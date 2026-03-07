package com.lazydev.provisioning.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

public class ProvisioningJobCreateDto {
  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 128)
  private String targetHost;

  @Getter
  @Setter
  @Min(1)
  @Max(65535)
  private Integer targetPort = 22;

  @Getter
  @Setter
  @NotNull
  private ProvisioningTargetOs targetOs;

  @Getter
  @Setter
  @NotNull
  private Long credentialId;

  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 256)
  private String serverUrl;

  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 64)
  private String pcGroup;

  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 64)
  private String adapter;

  @Getter
  @Setter
  @Size(max = 64)
  private String pcName;

  @Getter
  @Setter
  @Min(1)
  @Max(65535)
  private Integer machinePort = 9876;

  @Getter
  @Setter
  @NotBlank
  @Size(min = 1, max = 512)
  private String clientDownloadUrl;

  @Getter
  @Setter
  @Size(max = 64)
  @Pattern(regexp = "^[A-Za-z0-9_-]*$",
      message = "serviceName allows only letters, numbers, underscore and dash")
  private String serviceName;

  @Getter
  @Setter
  @Size(max = 512)
  private String clientInstallPath;

  @Getter
  @Setter
  @Size(max = 512)
  private String configPath;

  @Getter
  @Setter
  private Boolean useSudo = false;

  @Getter
  @Setter
  @Size(max = 512)
  private String sudoPassword;
}
