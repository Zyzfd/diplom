package com.lazydev.softwareinstall.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SoftwarePackageCreateWingetDto {
  @NotBlank
  @Size(max = 128)
  private String name;

  @NotBlank
  @Size(max = 256)
  private String packageId;

  @Size(max = 64)
  private String version;

  @Size(max = 64)
  private String source;

  @Size(max = 2000)
  private String overrideArgs;
}
