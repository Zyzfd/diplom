package com.lazydev.softwareinstall.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SoftwarePackageCreateLinuxRepositoryDto {
  private static final String PKG_PATTERN = "^[A-Za-z0-9.+:_@-]+$";

  @NotBlank
  @Size(max = 128)
  private String name;

  private List<@Pattern(regexp = PKG_PATTERN) @Size(max = 128) String> debianPackages;

  private List<@Pattern(regexp = PKG_PATTERN) @Size(max = 128) String> archPackages;

  private List<@Pattern(regexp = PKG_PATTERN) @Size(max = 128) String> calculatePackages;
}
