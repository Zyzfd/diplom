package com.lazydev.softwareinstall.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SoftwarePackageWindowsArchiveConfigDto {
  @NotBlank
  @Size(max = 512)
  private String selectedMsiPath;

  private List<@Size(max = 512) String> selectedMstPaths;

  private Map<@Size(max = 128) String, @Size(max = 512) String> installProperties;

  @Size(max = 2000)
  private String additionalArgs;
}
