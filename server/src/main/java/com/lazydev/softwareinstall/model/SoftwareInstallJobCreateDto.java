package com.lazydev.softwareinstall.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SoftwareInstallJobCreateDto {
  @NotNull
  private Long packageId;

  private List<Long> pcIds;

  private List<Long> pcGroupIds;

  @Size(max = 512)
  private String serverUrl;
}
