package com.lazydev.program.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

public class ProgramUpsertDto {
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String name;

  @NotBlank
  @Size(min = 4, max = 64)
  @Getter
  @Setter
  private String version;

  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String installSource;
}
